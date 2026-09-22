package com.officerdiary.tools

import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Auto-calculated pension-case format (महाराष्ट्र नागरी सेवा निवृत्तिवेतन प्रकरण नमुना).
 *
 * The office supplies only the abstract facts — name, dates, last basic pay, DA%, commutation%,
 * family — and everything derivable is computed and filled into the forms: qualifying service
 * (Y-M-D, month reckoned as 30), age next birthday, date pension commences, average pay (last ten
 * months), pension (50%), DCRG (capped ₹20 lakh), commutation value & residuary pension, and
 * family pension (enhanced 50% / normal 30%). Reuses [PensionCalculator] for the money figures.
 *
 * Produces a printable A4 HTML document (cover, forwarding letter, Form 5/6/3, break statement,
 * last pay certificate, list of documents). Figures are indicative; verify before use.
 */

data class PensionCaseInput(
    val name: String = "",
    val institute: String = "",
    val designation: String = "",
    val fatherName: String = "",
    val dob: String = "",
    val doa: String = "",
    val dor: String = "",
    val classOfPension: String = "",
    val place: String = "",
    val lastBasic: Long = 0L,
    val daPct: Double = 0.0,
    val commPct: Double = 40.0,
    // Optional: if the basic changed inside the last 10 months (e.g. an increment), give the
    // previous basic and the change date so the 10-month average is computed correctly and
    // compared with the last pay drawn. Used only when a pay level is NOT selected.
    val prevBasic: Long = 0L,
    val changeDate: String = "",
    // Pay स्तर (7th CPC level). When set, the last-10-months basic is derived automatically from
    // the pay matrix: months before the annual increment date draw the previous cell, months on
    // and after draw the current cell (last basic). incrementMonth: 0 = 1 Jan, 6 = 1 Jul.
    val payLevel: Int = 0,
    val incrementMonth: Int = 6,
)

object PensionCaseFormat {

    private const val DCRG_CEILING = 20_00_000L
    private val MONTHS_EN = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    private fun esc(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun f(value: String, minPx: Int = 220): String =
        "<span class=\"fill\" style=\"min-width:${minPx}px\">" +
            (if (value.isBlank()) "&nbsp;" else esc(value)) + "</span>"

    private fun blank(minPx: Int = 160): String =
        "<span class=\"fill\" style=\"min-width:${minPx}px\">&nbsp;</span>"

    private fun inr(v: Long): String =
        "Rs. " + NumberFormat.getNumberInstance(Locale("en", "IN")).format(v)

    private fun parseDate(s: String): Calendar? {
        val parts = s.trim().split(".", "/", "-").filter { it.isNotBlank() }
        if (parts.size != 3) return null
        val d = parts[0].trim().toIntOrNull() ?: return null
        val m = parts[1].trim().toIntOrNull() ?: return null
        val y = parts[2].trim().toIntOrNull() ?: return null
        if (y < 1900 || m !in 1..12 || d !in 1..31) return null
        return Calendar.getInstance().apply { clear(); set(y, m - 1, d) }
    }

    private data class Computed(
        val qualifyingYmd: String = "",
        val maxQualifying: String = "",
        val ageAtRetirement: String = "",
        val ageNextBirthday: Int = 0,
        val pensionCommences: String = "",
        val payForGratuity: String = "",
        val averagePay: String = "",
        val lastPayDrawn: String = "",
        val reckonedPay: String = "",
        val moreBeneficial: String = "",
        val proposedPension: String = "",
        val dcrg: String = "",
        val dcrgCapped: Boolean = false,
        val familyEnhanced: String = "",
        val familyNormal: String = "",
        val commPct: String = "",
        val commFactor: String = "",
        val commutedMonthly: String = "",
        val commutedValue: String = "",
        val residuaryPension: String = "",
        val daAmount: String = "",
        val monthRows: List<Pair<String, String>> = emptyList(),
    )

    private fun compute(inp: PensionCaseInput): Computed {
        val dob = parseDate(inp.dob)
        val doa = parseDate(inp.doa)
        val dor = parseDate(inp.dor)
        val basic = inp.lastBasic
        if (basic <= 0) return Computed()

        // Qualifying service (Y-M-D), month reckoned as thirty (per MCS Pension Rules note).
        var qualYmd = ""
        var maxQual = ""
        var halfYears = 0
        if (doa != null && dor != null) {
            var y = dor.get(Calendar.YEAR) - doa.get(Calendar.YEAR)
            var m = dor.get(Calendar.MONTH) - doa.get(Calendar.MONTH)
            var d = dor.get(Calendar.DAY_OF_MONTH) - doa.get(Calendar.DAY_OF_MONTH)
            if (d < 0) { d += 30; m -= 1 }
            if (m < 0) { m += 12; y -= 1 }
            qualYmd = "$y वर्षे $m महिने $d दिवस"
            // Gratuity: qualifying service capped at 33 years (66 six-monthly periods).
            var capY = y; var capM = m
            if (capY > 33 || (capY == 33 && (capM > 0 || d > 0))) { capY = 33; capM = 0 }
            maxQual = if (y >= 33) "33 वर्षे (कमाल)" else "$y वर्षे $m महिने"
            /*
             * MCS (Pension) Rules 1982, नियम ४९(२): अर्हताकारी सेवा सहामाही कालावधीत
             * मोजली जाते आणि ३ महिने किंवा त्याहून अधिक उरलेला भाग एक पूर्ण सहामाही
             * म्हणून धरला जातो. पूर्वी इथे नुसता भागाकार होता, त्यामुळे ३–५ महिने
             * उरणाऱ्या प्रत्येक निवृत्तासाठी एक सहामाही कमी मोजली जात होती —
             * म्हणजे उपदानात ०.२५ × वेतन एवढी घट (उदा. ₹१,३४,३०० वेतनावर ₹३३,५७५).
             * GratuityCalculator.kt:65 मध्ये हाच नियम आधीच बरोबर लिहिला आहे.
             */
            val capMonths = capY * 12 + capM
            halfYears = (capMonths / 6 + if (capMonths % 6 >= 3) 1 else 0).coerceIn(0, 66)
        }

        // Age at retirement + age next birthday (age attained in the retirement year — the
        // commutation application is filed before superannuation, so the factor uses that age).
        var ageRet = ""
        var ageNext = 0
        if (dob != null && dor != null) {
            var a = dor.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
            val beforeBirthday = dor.get(Calendar.MONTH) < dob.get(Calendar.MONTH) ||
                (dor.get(Calendar.MONTH) == dob.get(Calendar.MONTH) &&
                    dor.get(Calendar.DAY_OF_MONTH) < dob.get(Calendar.DAY_OF_MONTH))
            if (beforeBirthday) a -= 1
            ageRet = "$a वर्षे"
            ageNext = dor.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
        }

        // Last ten months' basic, month by month.
        //   • Pay level selected → derive from the pay matrix: the previous cell (one step down)
        //     applies for months before the annual increment date, the current cell after it.
        //   • Otherwise → optional manual previous-basic / change-date.
        val cells = if (inp.payLevel in PayMatrix.MIN_LEVEL..PayMatrix.MAX_LEVEL)
            PayMatrix.cellsForLevel(inp.payLevel) else emptyList()
        val basicInt = basic.toInt()
        val curIdx = if (cells.isNotEmpty()) {
            val exact = cells.indexOf(basicInt)
            if (exact >= 0) exact else cells.indexOfFirst { it >= basicInt }.let { if (it < 0) cells.size - 1 else it }
        } else -1
        val prevCell: Long = if (curIdx > 0) cells[curIdx - 1].toLong() else 0L
        val levelActive = curIdx > 0 && prevCell > 0

        val change = parseDate(inp.changeDate)
        val changeKey = if (change != null) change.get(Calendar.YEAR) * 12 + change.get(Calendar.MONTH) else Int.MIN_VALUE
        val usePrev = inp.prevBasic > 0 && change != null

        // The annual increment date (1st of incrementMonth) that falls inside the 10-month window.
        var incKey = Int.MAX_VALUE
        if (levelActive && dor != null) {
            for (i in 9 downTo 0) {
                val cc = dor.clone() as Calendar; cc.add(Calendar.MONTH, -i)
                if (cc.get(Calendar.MONTH) == inp.incrementMonth) {
                    incKey = cc.get(Calendar.YEAR) * 12 + inp.incrementMonth
                    break
                }
            }
        }

        val monthRows = ArrayList<Pair<String, String>>()
        var sumBasic = 0L
        var count = 0
        if (dor != null) {
            for (i in 9 downTo 0) {
                val cc = dor.clone() as Calendar
                cc.add(Calendar.MONTH, -i)
                val label = MONTHS_EN[cc.get(Calendar.MONTH)] + " " + cc.get(Calendar.YEAR)
                val key = cc.get(Calendar.YEAR) * 12 + cc.get(Calendar.MONTH)
                val mBasic = when {
                    // No increment inside the window → the basic was the same all 10 months.
                    levelActive -> if (incKey != Int.MAX_VALUE && key < incKey) prevCell else basic
                    usePrev && key < changeKey -> inp.prevBasic
                    else -> basic
                }
                monthRows.add(label to inr(mBasic))
                sumBasic += mBasic
                count++
            }
        }

        // Pension emoluments = the more beneficial of last pay drawn vs. average of last 10 months.
        val avg = if (count > 0) (sumBasic.toDouble() / count).roundToLong() else basic
        val lastPay = basic
        val reckoned = maxOf(avg, lastPay)
        val moreBenef = when {
            count == 0 -> ""
            avg == lastPay -> "समान — दोन्ही ${inr(lastPay)}"
            reckoned == lastPay -> "अंतिम वेतन (Last pay drawn) अधिक लाभदायक"
            else -> "मागील १० महिन्यांची सरासरी अधिक लाभदायक"
        }

        val out = PensionCalculator.compute(reckoned, inp.daPct, inp.commPct, if (ageNext > 0) ageNext else 60)

        // DCRG = ¼ × (last pay + DA) × six-monthly periods, ≤ 16½ × emoluments, capped at ₹20 lakh.
        val da = (lastPay * inp.daPct / 100.0).roundToLong()
        val emol = lastPay + da
        val dcrgRaw = if (halfYears > 0)
            minOf((0.25 * emol * halfYears).roundToLong(), (16.5 * emol).roundToLong()) else 0L
        val dcrg = dcrgRaw.coerceAtMost(DCRG_CEILING)

        // Date pension commences = day after retirement.
        val commences = dor?.let {
            val c = it.clone() as Calendar
            c.add(Calendar.DAY_OF_MONTH, 1)
            PayFixation.formatDateMr(c.timeInMillis)
        } ?: ""

        return Computed(
            qualifyingYmd = qualYmd,
            maxQualifying = maxQual,
            ageAtRetirement = ageRet,
            ageNextBirthday = ageNext,
            pensionCommences = commences,
            payForGratuity = inr(emol),
            averagePay = inr(avg),
            lastPayDrawn = inr(lastPay),
            reckonedPay = inr(reckoned),
            moreBeneficial = moreBenef,
            proposedPension = inr(out.servicePensionMonthly),
            dcrg = if (dcrg > 0) inr(dcrg) else "",
            dcrgCapped = dcrgRaw > DCRG_CEILING,
            familyEnhanced = inr(out.familyPensionEnhancedMonthly),
            familyNormal = inr(out.familyPensionMonthly),
            commPct = "${inp.commPct.roundToLong()}%",
            commFactor = if (ageNext > 0) String.format(Locale.ENGLISH, "%.3f", out.commutationFactor) else "",
            commutedMonthly = inr(out.commutedAmountMonthly),
            commutedValue = inr(out.lumpSumCommutation),
            residuaryPension = inr(out.reducedPensionMonthly),
            daAmount = inr(da),
        )
    }

    fun buildHtml(inp: PensionCaseInput): String {
        val cls = inp.classOfPension.ifBlank { "Superannuation" }
        val c = compute(inp)
        val sb = StringBuilder()
        sb.append(
            """
<!DOCTYPE html><html><head><meta charset="utf-8">
<style>
  @page { size: A4; margin: 12mm; }
  * { box-sizing: border-box; }
  body { font-family: 'Noto Sans', Arial, sans-serif; font-size: 12px; color: #000; }
  .form { page-break-after: always; }
  .form:last-child { page-break-after: auto; }
  .title { text-align: center; font-weight: bold; font-size: 15px; margin: 4px 0 2px; }
  .box { display: inline-block; border: 1.5px solid #000; padding: 3px 14px; font-weight: bold; font-size: 14px; }
  .sub { text-align: center; font-weight: bold; margin: 2px 0 10px; }
  .center { text-align: center; }
  .row { display: flex; margin: 5px 0; align-items: flex-start; }
  .lbl { width: 46%; padding-right: 6px; }
  .col { width: 4%; }
  .val { width: 50%; font-weight: 600; }
  .fill { display: inline-block; border-bottom: 1px dotted #000; min-height: 15px; padding: 0 4px; }
  table { border-collapse: collapse; width: 100%; margin-top: 8px; }
  th, td { border: 1px solid #000; padding: 4px 6px; font-size: 11px; text-align: center; }
  th { background: #f0f0f0; }
  .left { text-align: left; }
  .sign { display: flex; justify-content: space-between; margin-top: 34px; font-size: 11px; }
  p { margin: 6px 0; line-height: 1.5; }
  .hdr-note { font-size: 10px; color: #333; }
</style></head><body>
"""
        )

        fun headerRows(): String = """
  <div class="row"><div class="lbl">1) Name of the Employee (Pensioner)</div><div class="col">:</div><div class="val">${f(inp.name)}</div></div>
  <div class="row"><div class="lbl">2) Name of the Institution / College where last employed</div><div class="col">:</div><div class="val">${f(inp.institute)}</div></div>
  <div class="row"><div class="lbl">3) Designation at the time of retirement</div><div class="col">:</div><div class="val">${f(inp.designation)}</div></div>
  <div class="row"><div class="lbl">4) Date of Birth</div><div class="col">:</div><div class="val">${f(inp.dob, 160)}</div></div>
  <div class="row"><div class="lbl">5) Date of appointment</div><div class="col">:</div><div class="val">${f(inp.doa, 160)}</div></div>
  <div class="row"><div class="lbl">6) Date of retirement</div><div class="col">:</div><div class="val">${f(inp.dor, 160)}</div></div>
  <div class="row"><div class="lbl">7) Class of Pension</div><div class="col">:</div><div class="val">${f(cls, 160)}</div></div>
"""

        // 1) Cover — PENSION CASE
        sb.append(
            """
<div class="form">
  <div class="center"><span class="box">PENSION CASE</span></div>
  <div class="sub">निवृत्तिवेतन प्रकरण</div>
  ${headerRows()}
  <div class="row"><div class="lbl">8) Break in service, if any</div><div class="col">:</div><div class="val">${f("NO", 120)}</div></div>
  <div class="row"><div class="lbl">9) Whether break condoned by the competent authority</div><div class="col">:</div><div class="val">${f("N.A.", 120)}</div></div>
  <div class="row"><div class="lbl">10) Total qualifying service to be counted</div><div class="col">:</div><div class="val">${f(c.qualifyingYmd)}</div></div>
  <div class="row"><div class="lbl">11) Maximum qualifying service for pension &amp; gratuity</div><div class="col">:</div><div class="val">${f(c.maxQualifying)}</div></div>
  <div class="row"><div class="lbl">12) Bank Account No. / Bank / Branch / Mobile No.</div><div class="col">:</div><div class="val">${blank()}</div></div>
  <div class="sign"><div>Countersigned by -</div><div>Signature of Head of College</div></div>
</div>
"""
        )

        // 2) Form No. 7 — Forwarding letter
        sb.append(
            """
<div class="form">
  <div class="center"><span class="box">Form No. 7</span></div>
  <div class="sub">(See Rule 123 (1))</div>
  <div class="row"><div class="lbl">No.</div><div class="col">:</div><div class="val">${blank(120)}</div></div>
  <div class="row"><div class="lbl">Place</div><div class="col">:</div><div class="val">${f(inp.place, 120)}</div></div>
  <div class="row"><div class="lbl">Date</div><div class="col">:</div><div class="val">${blank(120)}</div></div>
  <p>To,<br><b>The Accountant General</b>,<br>101, Maharshi Karve Road, Maharashtra State, Mumbai - 400 020.</p>
  <p><b>Subject:</b> Non-Govt. aided and Recognized Sr. College. Pension Case of ${f(inp.name, 180)}, ${f(inp.designation, 150)}.</p>
  <p>Sir,</p>
  <p>I am directed to forward herewith the pension papers of ${f(inp.name, 180)}, ${f(inp.designation, 150)}. The details of Government dues which will remain outstanding on the date of retirement and which need to be recovered out of the Death-Cum-Retirement Gratuity are indicated below:-</p>
  <p>a) Balance of House Building or Conveyance Advance &mdash; ${f("NIL", 70)}<br>
     b) Over payment of Pay and Allowance including Leave-Salary &mdash; ${f("NIL", 70)}<br>
     c) Income Tax deductible at source under the Income Tax Act, 1961 &mdash; ${f("NIL", 70)}<br>
     d) Arrears of licence fee for occupation of Govt. Accommodation &mdash; ${f("NIL", 70)}<br>
     e) Licence fee for retention of Govt. accommodation &mdash; ${f("NIL", 70)}<br>
     f) Any other assessed dues and nature thereof &mdash; ${f("NIL", 70)}</p>
  <p>a) No Departmental enquiry is either pending or proposed to be held against the Pensioner. &nbsp; ${f("NIL", 70)}<br>
     b) If a Departmental enquiry is pending, provisional pension sanctioned Rs. ${f("NIL", 60)} w.e.f. ${blank(90)}.</p>
  <p>1) Your attention is invited to the list of enclosures forwarded herewith. 2) The receipt of this letter may be acknowledged. 3) The Death-Cum-Retirement Gratuity will be drawn and disbursed by the Sub Treasury Office on receipt of authority from you.</p>
  <div class="sign"><div>Countersigned by -</div><div>Signature of Head of College</div></div>
</div>
"""
        )

        // 3) Form No. 5 — Particulars
        sb.append(
            """
<div class="form">
  <div class="center"><span class="box">Form No. 5</span></div>
  <div class="sub">(See Rule 121 (1)(c) and 123 (1))</div>
  <div class="center hdr-note">PARTICULARS TO BE OBTAINED BY THE HEAD OF OFFICE FROM THE RETIRING GOVERNMENT SERVANT EIGHT MONTHS BEFORE THE DATE OF RETIREMENT</div>
  <br>
  <div class="row"><div class="lbl">1) Name of the Government Servant</div><div class="col">:</div><div class="val">${f(inp.name)}</div></div>
  <div class="row"><div class="lbl">2) a) Date of Birth</div><div class="col">:</div><div class="val">${f(inp.dob, 160)}</div></div>
  <div class="row"><div class="lbl">&nbsp;&nbsp;&nbsp;&nbsp;b) Date of Retirement</div><div class="col">:</div><div class="val">${f(inp.dor, 160)}</div></div>
  <div class="row"><div class="lbl">3) Two Specimen Signatures (separate sheet, attested)</div><div class="col">:</div><div class="val">${blank()}</div></div>
  <div class="row"><div class="lbl">4) Three Passport Size photographs with spouse</div><div class="col">:</div><div class="val">${blank()}</div></div>
  <div class="row"><div class="lbl">5) Two slips of height &amp; identification marks (attested)</div><div class="col">:</div><div class="val">${blank()}</div></div>
  <div class="row"><div class="lbl">6) Permanent address</div><div class="col">:</div><div class="val">${blank(260)}</div></div>
  <div class="row"><div class="lbl">7) Address after retirement</div><div class="col">:</div><div class="val">${blank(260)}</div></div>
  <div class="row"><div class="lbl">8) Treasury / Bank branch for drawing pension</div><div class="col">:</div><div class="val">${blank(260)}</div></div>
  <div class="row"><div class="lbl">9) Details of Family on Form No. 3</div><div class="col">:</div><div class="val">${f("Enclosed", 140)}</div></div>
  <div class="sign"><div>Signature of Pensioner</div><div>Attested by</div></div>
</div>
"""
        )

        // 4) Form No. 6 — Assessment (auto-filled)
        val payRows = buildString {
            val rows = c.monthRows.ifEmpty { List(10) { "" to "" } }
            rows.forEachIndexed { i, (mon, pay) ->
                append(
                    "<tr><td>${i + 1}</td><td>${if (mon.isBlank()) "&nbsp;" else esc(mon)}</td>" +
                        "<td>${if (pay.isBlank()) "&nbsp;" else esc(pay)}</td><td>0</td>" +
                        "<td>${if (pay.isBlank()) "&nbsp;" else esc(pay)}</td></tr>"
                )
            }
        }
        sb.append(
            """
<div class="form">
  <div class="center"><span class="box">Form No. 6</span></div>
  <div class="sub">(See Rule 120, 122 (1) &amp; 127 (1)(7)) &mdash; FORM OF ASSESSING PENSION AND GRATUITY</div>
  <div class="center hdr-note">PART - I</div>
  <div class="row"><div class="lbl">1) Name of the employee (Pensioner)</div><div class="col">:</div><div class="val">${f(inp.name)}</div></div>
  <div class="row"><div class="lbl">2) Father's / Husband's Name</div><div class="col">:</div><div class="val">${f(inp.fatherName, 240)}</div></div>
  <div class="row"><div class="lbl">3) Date of Birth</div><div class="col">:</div><div class="val">${f(inp.dob, 160)}</div></div>
  <div class="row"><div class="lbl">4) Permanent / last appointment &amp; establishment</div><div class="col">:</div><div class="val">${f(inp.institute, 240)}</div></div>
  <div class="row"><div class="lbl">5) Date of beginning of service</div><div class="col">:</div><div class="val">${f(inp.doa, 160)}</div></div>
  <div class="row"><div class="lbl">6) Date of ending of service</div><div class="col">:</div><div class="val">${f(inp.dor, 160)}</div></div>
  <div class="row"><div class="lbl">7) Class of Pension</div><div class="col">:</div><div class="val">${f(cls, 160)}</div></div>
  <div class="row"><div class="lbl">8) Total qualifying service</div><div class="col">:</div><div class="val">${f(c.qualifyingYmd)}</div></div>
  <div class="center hdr-note" style="margin-top:8px">Average Personal Pay (Pay earned during the last ten months of service)</div>
  <table>
    <tr><th>Sr.</th><th>Month &amp; Year</th><th>Pay</th><th>Grade Pay</th><th>Total</th></tr>
    $payRows
    <tr><td colspan="2" class="left"><b>Total / Average of last 10 months</b></td><td colspan="3">${f(c.averagePay, 140)}</td></tr>
  </table>
  <div class="row" style="margin-top:8px"><div class="lbl">Average pay (last 10 months)</div><div class="col">:</div><div class="val">${f(c.averagePay, 160)}</div></div>
  <div class="row"><div class="lbl">Last pay drawn</div><div class="col">:</div><div class="val">${f(c.lastPayDrawn, 160)}</div></div>
  <div class="row"><div class="lbl">Pay reckoned for pension (more beneficial)</div><div class="col">:</div><div class="val">${f(c.reckonedPay, 160)}${if (c.moreBeneficial.isBlank()) "" else " <span class=\"hdr-note\">(" + esc(c.moreBeneficial) + ")</span>"}</div></div>
  <div class="row"><div class="lbl">15) Emoluments for Gratuity (last pay + DA)</div><div class="col">:</div><div class="val">${f(c.payForGratuity, 160)}</div></div>
  <div class="row"><div class="lbl">18) Proposed Pension (monthly, 50%)</div><div class="col">:</div><div class="val">${f(c.proposedPension, 160)}</div></div>
  <div class="row"><div class="lbl">&nbsp;&nbsp;&nbsp;&nbsp;Proposed relief of Pension</div><div class="col">:</div><div class="val">${f(if (c.proposedPension.isBlank()) "" else c.proposedPension + " + लागू DA", 220)}</div></div>
  <div class="row"><div class="lbl">19) Proposed Death-Cum-Retirement Gratuity</div><div class="col">:</div><div class="val">${f(c.dcrg, 160)}${if (c.dcrgCapped) " <span class=\"hdr-note\">(₹20 लाख कमाल मर्यादा लागू)</span>" else ""}</div></div>
  <div class="row"><div class="lbl">20) Date from which Pension is to commence</div><div class="col">:</div><div class="val">${f(c.pensionCommences, 160)}</div></div>
  <div class="row"><div class="lbl">26) Family Pension &mdash; before age 65 (enhanced 50%)</div><div class="col">:</div><div class="val">${f(c.familyEnhanced, 160)}</div></div>
  <div class="row"><div class="lbl">&nbsp;&nbsp;&nbsp;&nbsp;Family Pension &mdash; after age 65 (normal 30%)</div><div class="col">:</div><div class="val">${f(c.familyNormal, 160)}</div></div>
  <div class="center hdr-note" style="margin-top:10px">Commutation of Pension (Form A / B)</div>
  <div class="row"><div class="lbl">Fraction of pension commuted</div><div class="col">:</div><div class="val">${f(c.commPct, 120)}</div></div>
  <div class="row"><div class="lbl">Age next birthday / Commutation factor</div><div class="col">:</div><div class="val">${f(if (c.ageNextBirthday > 0) "${c.ageNextBirthday}" else "", 60)} / ${f(c.commFactor, 90)}</div></div>
  <div class="row"><div class="lbl">Commuted portion of pension (monthly)</div><div class="col">:</div><div class="val">${f(c.commutedMonthly, 160)}</div></div>
  <div class="row"><div class="lbl">Commuted Value of Pension (lump sum)</div><div class="col">:</div><div class="val">${f(c.commutedValue, 160)}</div></div>
  <div class="row"><div class="lbl">Residuary Pension after commutation</div><div class="col">:</div><div class="val">${f(c.residuaryPension, 160)}</div></div>
  <div class="sign"><div>Countersigned by -</div><div>Signature of Head of College</div></div>
</div>
"""
        )

        // 5) Form No. 3 — Details of Family (blank rows for manual entry)
        val famRows = buildString {
            repeat(5) { i ->
                append("<tr><td>${i + 1}</td><td class=\"left\">&nbsp;</td><td>&nbsp;</td><td>&nbsp;</td><td>&nbsp;</td></tr>")
            }
        }
        sb.append(
            """
<div class="form">
  <div class="center"><span class="box">Form No. 3</span></div>
  <div class="sub">Details of Family (See Rule 115 (1))</div>
  <div class="row"><div class="lbl">Name of the employee (Pensioner)</div><div class="col">:</div><div class="val">${f(inp.name)}</div></div>
  <div class="row"><div class="lbl">Designation</div><div class="col">:</div><div class="val">${f(inp.designation)}</div></div>
  <div class="row"><div class="lbl">Date of Birth / Date of Appointment</div><div class="col">:</div><div class="val">${f(inp.dob, 130)} / ${f(inp.doa, 130)}</div></div>
  <table>
    <tr><th>Sr.</th><th>Name of the Family Member</th><th>Date of Birth</th><th>Relationship</th><th>Remarks</th></tr>
    $famRows
  </table>
  <p class="hdr-note">I hereby undertake to keep the above particulars up to date by notifying the Audit Office / Head of Office of any addition or alteration.</p>
  <div class="sign"><div>Countersigned by -</div><div>Signature of Head of College</div></div>
</div>
"""
        )

        // 6) Break-in-service statement
        sb.append(
            """
<div class="form">
  <div class="title">MAHARASHTRA CIVIL SERVICE (PENSION) RULES - 1982</div>
  <div class="sub">STATEMENT SHOWING THE HISTORY OF BREAKS IN SERVICE</div>
  <div class="row"><div class="lbl">Name</div><div class="col">:</div><div class="val">${f(inp.name)}</div></div>
  <table>
    <tr><th>Sr.</th><th>Institution where break took place</th><th>Reason</th><th>From</th><th>To</th><th>Period (Y-M-D)</th><th>Condoned (Rule 48)</th><th>Remark</th></tr>
    <tr><td colspan="8" style="height:60px"><b>NO BREAK IN SERVICE</b></td></tr>
  </table>
  <div class="sign"><div>Signature of the Pensioner</div><div>Signature of the Head of the College</div></div>
</div>
"""
        )

        // 7) Last Pay Certificate (auto-filled basic + DA)
        sb.append(
            """
<div class="form">
  <div class="title">PAY CERTIFICATE</div>
  <div class="sub">Last Pay Certificate of ${f(inp.name, 200)}, ${f(inp.designation, 150)}</div>
  <p>Proceeding on ${f(cls, 140)} on ${f(inp.dor, 130)}. Paid up to ${f(inp.dor, 120)} at the following rates:-</p>
  <table>
    <tr><th class="left">Particulars</th><th>Amount</th><th class="left">Particulars</th><th>Amount</th></tr>
    <tr><td class="left">Substantive Pay</td><td>${f(if (inp.lastBasic > 0) inr(inp.lastBasic) else "", 110)}</td><td class="left">Dearness Allowance</td><td>${f(c.daAmount, 110)}</td></tr>
    <tr><td class="left">A.G.P.</td><td>0</td><td class="left">C.L.A.</td><td>0</td></tr>
    <tr><td class="left">Special Pay</td><td>0</td><td class="left">H.R.A.</td><td>&nbsp;</td></tr>
    <tr><td class="left">Personal Pay</td><td>0</td><td class="left">Transport Allowance</td><td>&nbsp;</td></tr>
    <tr><td class="left">Income Tax</td><td>&nbsp;</td><td class="left">G.P.F. / Others</td><td>&nbsp;</td></tr>
  </table>
  <p class="hdr-note">Recoveries, leave-salary and income-tax details, if any, are noted on the reverse.</p>
  <div class="sign"><div>Countersigned by -</div><div>Signature of Head of College</div></div>
</div>
"""
        )

        // 8) List of documents attached
        val docs = listOf(
            "Form No. 7 (covering letter to A.G.), Form No. 5 (particulars), Form No. 4 (Family Pension nomination), Form No. 6 (assessment), Form No. 1 (D.C.R.G. nomination), Form No. 3 (family details).",
            "Statement of History of Break in Service and letter of condonation, if any.",
            "Last Pay Certificate.",
            "Full-time employment and college recognition certificates.",
            "Specimen Signature &amp; Photograph (in duplicate); Thumb Impression Card &amp; Descriptive Roll (in duplicate).",
            "Challan / certificate regarding refund of Management Share; month-wise details of Management Share.",
            "Application for Commutation of Pension in Form A / B.",
            "Miscellaneous certificate regarding suspension / extension / re-employment.",
            "Original Service Book (Part I to IV).",
        )
        val docRows = docs.mapIndexed { i, d ->
            "<tr><td>${i + 1}</td><td class=\"left\">$d</td><td>&nbsp;</td></tr>"
        }.joinToString("")
        sb.append(
            """
<div class="form">
  <div class="title">LIST OF DOCUMENTS ATTACHED WITH THE PENSION CASE</div>
  <br>
  <div class="row"><div class="lbl">Name of the employee (Pensioner)</div><div class="col">:</div><div class="val">${f(inp.name)}</div></div>
  <div class="row"><div class="lbl">Designation</div><div class="col">:</div><div class="val">${f(inp.designation)}</div></div>
  <div class="row"><div class="lbl">College where last employed</div><div class="col">:</div><div class="val">${f(inp.institute)}</div></div>
  <div class="row"><div class="lbl">Date of retirement</div><div class="col">:</div><div class="val">${f(inp.dor, 160)}</div></div>
  <table>
    <tr><th>Sr.</th><th class="left">Particulars of the Documents</th><th>Page No.</th></tr>
    $docRows
  </table>
  <div class="sign"><div>Countersigned by -</div><div>Signature of Head of College</div></div>
</div>
"""
        )

        sb.append("</body></html>")
        return sb.toString()
    }
}
