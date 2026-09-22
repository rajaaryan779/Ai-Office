package com.officerdiary.tools

import com.officerdiary.util.XlsxExporter
import com.officerdiary.util.XlsxExporter.Cell

/**
 * Builds a FORM NO. 16 (Part B) style TDS-on-salary statement as spreadsheet rows.
 *
 * This is an informational salary + tax computation in the Form 16 layout — it is
 * NOT a substitute for the employer-issued, TRACES-generated Form 16. It works for
 * both the new and old tax regimes and shows the 12-month salary spread.
 *
 * Statutory basis: Section 203 of the Income-tax Act, 1961 (certificate for tax
 * deducted at source), Rule 31 of the Income-tax Rules, standard deduction u/s
 * 16(ia), Chapter VI-A deductions (old regime), rebate u/s 87A, and Health &
 * Education Cess @ 4%.
 */
object Form16Builder {

    data class Identity(
        val employeeName: String,
        val pan: String,
        val tan: String,
        val employerName: String,
    )

    private val PAN_RE = Regex("^[A-Z]{5}[0-9]{4}[A-Z]$")
    private val TAN_RE = Regex("^[A-Z]{4}[0-9]{5}[A-Z]$")

    fun isValidPan(pan: String) = PAN_RE.matches(pan.trim().uppercase())
    fun isValidTan(tan: String) = TAN_RE.matches(tan.trim().uppercase())

    // Salary months of an Indian financial year, April → March.
    private val FY_MONTHS = listOf(
        "April", "May", "June", "July", "August", "September",
        "October", "November", "December", "January", "February", "March",
    )

    /**
     * @param monthlySalary actual gross salary for each of the 12 FY months (April → March).
     *                      Empty (or all-zero) falls back to an even Gross ÷ 12 spread.
     * @param monthlyTds    actual TDS deducted each month; empty falls back to Total Tax ÷ 12.
     */
    fun build(
        id: Identity,
        input: TaxInput,
        out: TaxOutput,
        monthlySalary: List<Double> = emptyList(),
        monthlyTds: List<Double> = emptyList(),
    ): List<List<Cell>> {
        val rows = mutableListOf<List<Cell>>()
        fun head(a: String, b: String = "") = rows.add(listOf(XlsxExporter.header(a), XlsxExporter.header(b)))
        fun kv(k: String, v: Cell) = rows.add(listOf(XlsxExporter.text(k), v))
        fun kvLabel(k: String, v: Cell) = rows.add(listOf(XlsxExporter.label(k), v))
        fun note(s: String) = rows.add(listOf(XlsxExporter.text(s)))
        fun blank() = rows.add(listOf(XlsxExporter.text("")))

        head("FORM NO. 16  (Part B)")
        note("Certificate under Section 203 of the Income-tax Act, 1961 for tax deducted at source on salary")
        note("(Informational — not a substitute for the employer's TRACES-generated Form 16)")
        blank()

        // Parties
        head("Details of Employer (Deductor)")
        kv("Name of Employer", XlsxExporter.text(id.employerName.ifBlank { "—" }))
        kv("TAN of Deductor", XlsxExporter.text(id.tan.trim().uppercase()))
        blank()
        head("Details of Employee (Deductee)")
        kv("Name of Employee", XlsxExporter.text(id.employeeName.trim()))
        kv("PAN of Employee", XlsxExporter.text(id.pan.trim().uppercase()))
        blank()
        kv("Financial Year", XlsxExporter.text(input.fy.labelMr))
        kv("Assessment Year", XlsxExporter.text(input.fy.labelAyEn))
        kv("Tax Regime", XlsxExporter.text(out.regimeLabelMr))
        blank()

        // 1. Gross salary
        head("Computation of Income & Tax")
        kvLabel("1. Gross Salary (Annual)", XlsxExporter.rupee(input.grossAnnual))
        kv("     Monthly Salary (Gross ÷ 12)", XlsxExporter.rupee(input.grossAnnual / 12.0))
        blank()

        // 2. Deductions
        kvLabel("2. Less: Standard Deduction u/s 16(ia)", XlsxExporter.rupee(out.standardDeduction))
        // Employer's NPS contribution u/s 80CCD(2) — deductible under BOTH regimes.
        if (out.npsEmployerDeduction > 0)
            kv("     Less: Employer's NPS contribution u/s 80CCD(2)", XlsxExporter.rupee(out.npsEmployerDeduction))
        if (input.regime == Regime.OLD) {
            note("3. Less: Deductions under Chapter VI-A")
            if (input.section80C > 0) kv("     u/s 80C", XlsxExporter.rupee(minOf(input.section80C, 150_000.0)))
            if (input.section80D > 0) kv("     u/s 80D", XlsxExporter.rupee(input.section80D))
            if (out.npsEmployeeDeduction > 0)
                kv("     Employee's own NPS u/s 80CCD(1B)", XlsxExporter.rupee(out.npsEmployeeDeduction))
            if (input.hraExemption > 0) kv("     HRA exemption u/s 10(13A)", XlsxExporter.rupee(input.hraExemption))
            if (input.homeLoanInterest24b > 0)
                kv("     Interest on housing loan u/s 24(b)", XlsxExporter.rupee(minOf(input.homeLoanInterest24b, 200_000.0)))
            if (input.otherDeductions > 0) kv("     Other deductions", XlsxExporter.rupee(input.otherDeductions))
        }
        kvLabel("Total Deductions", XlsxExporter.rupee(out.totalDeductions))
        blank()

        // Taxable income
        kvLabel("Total Taxable Income", XlsxExporter.rupee(out.taxableIncome))
        blank()

        // Tax computation
        kvLabel("Tax on Total Income (slab-wise)", XlsxExporter.rupee(out.baseTax))
        out.slabs.forEach { s ->
            kv("     ${s.rangeLabel}  @ ${(s.rate * 100).toInt()}%", XlsxExporter.rupee(s.tax))
        }
        if (out.rebate87A > 0) kv("Less: Rebate u/s 87A", XlsxExporter.rupee(out.rebate87A))
        kv("Tax after Rebate", XlsxExporter.rupee(out.taxAfterRebate))
        kv("Add: Health & Education Cess @ 4%", XlsxExporter.rupee(out.cess))
        kvLabel("Total Tax Payable (TDS for the year)", XlsxExporter.rupee(out.totalTax))
        kv("Average Monthly TDS (÷ 12)", XlsxExporter.rupee(out.monthlyTds))
        blank()

        // 12-month salary spread — actual month-wise figures when supplied, else an even spread.
        head("महिनानिहाय वेतन व TDS / Month-wise Salary & TDS (12 months)")
        rows += listOf(
            XlsxExporter.label("महिना / Month"),
            XlsxExporter.label("एकूण वेतन / Gross Salary"),
            XlsxExporter.label("कपात TDS / TDS Deducted"),
        )
        val evenGross = input.grossAnnual / 12.0
        val evenTds = out.totalTax / 12.0
        val useActualSalary = monthlySalary.size == 12 && monthlySalary.sum() > 0
        val useActualTds = monthlyTds.size == 12 && monthlyTds.sum() > 0
        FY_MONTHS.forEachIndexed { i, m ->
            val sal = if (useActualSalary) monthlySalary[i] else evenGross
            val tds = if (useActualTds) monthlyTds[i] else evenTds
            rows += listOf(XlsxExporter.text(m), XlsxExporter.rupee(sal), XlsxExporter.rupee(tds))
        }
        val totalSalary = if (useActualSalary) monthlySalary.sum() else input.grossAnnual
        val totalTdsPaid = if (useActualTds) monthlyTds.sum() else out.totalTax
        rows += listOf(
            XlsxExporter.label("एकूण / Total"),
            XlsxExporter.rupee(totalSalary),
            XlsxExporter.rupee(totalTdsPaid),
        )
        if (useActualTds) {
            // What the employee still owes (or is owed) against the computed liability.
            val balance = out.totalTax - totalTdsPaid
            if (balance > 0) {
                kvLabel("शिल्लक देय कर / Balance Tax Payable", XlsxExporter.rupee(balance))
            } else if (balance < 0) {
                kvLabel("परतावा देय / Refund Due", XlsxExporter.rupee(-balance))
            }
        }
        blank()

        // Rules / notes
        head("Notes & Applicable Rules")
        note("• Certificate issued under Section 203 of the Income-tax Act, 1961; format per Rule 31.")
        note("• Standard Deduction u/s 16(ia): ₹75,000 (new regime) / ₹50,000 (old regime).")
        if (input.regime == Regime.NEW) {
            note("• New regime u/s 115BAC: Chapter VI-A deductions (except employer NPS 80CCD(2)) not available.")
            note("• Rebate u/s 87A: nil tax up to ₹12,00,000 taxable income (FY 2025-26).")
        } else {
            note("• Old regime: Chapter VI-A deductions apply; rebate u/s 87A up to ₹5,00,000 taxable income.")
        }
        note("• Employer's NPS contribution u/s 80CCD(2) is deductible under BOTH regimes " +
            "(up to 14% of Basic+DA for State/Central Government employees).")
        if (input.regime == Regime.OLD)
            note("• Employee's own NPS u/s 80CCD(1B): additional deduction up to ₹50,000 (old regime only).")
        note("• Health & Education Cess levied @ 4% on income-tax after rebate.")
        note("• This statement is an estimate for the employee's reference and self-verification.")
        blank()
        rows += listOf(XlsxExporter.text("Place: ____________"), XlsxExporter.text("Signature of person responsible for deduction"))
        rows += listOf(XlsxExporter.text("Date: ____________"), XlsxExporter.text("Full Name: ____________  Designation: ____________"))
        return rows
    }
}
