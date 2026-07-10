$ErrorActionPreference = "Continue"
$base = "https://mahakosh.maharashtra.gov.in/"
$root = Join-Path $PSScriptRoot "..\OFFICER DIARY"

function Download-PDF($subdir, $remoteUrl, $localName) {
    $folder = Join-Path $root $subdir
    if (-not (Test-Path $folder)) { New-Item -ItemType Directory -Force -Path $folder | Out-Null }
    $out = Join-Path $folder $localName
    if (Test-Path $out) {
        $sz = (Get-Item $out).Length
        if ($sz -gt 1000) {
            Write-Host "skip $localName ($([math]::Round($sz/1KB)) KB)"
            return
        }
    }
    & curl.exe -sk -L --max-time 90 -o $out $remoteUrl
    if (Test-Path $out) {
        $sz = (Get-Item $out).Length
        if ($sz -lt 1000) {
            Remove-Item $out -Force
            Write-Host "FAIL $localName (too small)"
        } else {
            Write-Host "OK   $localName ($([math]::Round($sz/1KB)) KB)"
        }
    } else {
        Write-Host "FAIL $localName (no output)"
    }
}

$books = @(
    @{ url="images/stories/acts/B_F_R.pdf"; name="Bombay Financial Rules (BFR).pdf" }
    @{ url="images/stories/acts/the_bombay_treasury_rules_1968_dated_14032012.pdf"; name="Bombay Treasury Rules 1968.pdf" }
    @{ url="images/stories/acts/MCS_Conduct_Rules1979.pdf"; name="MCS Conduct Rules 1979.pdf" }
    @{ url="images/stories/acts/MCS_DisciplineandAppealRules_1979.pdf"; name="MCS Discipline and Appeal Rules 1979.pdf" }
    @{ url="images/stories/acts/maharashtra_civil_service_revised_pay_rules_2009_1.pdf"; name="Maharashtra CS Revised Pay Rules 2009.pdf" }
    @{ url="images/stories/acts/officers_hand_book_2016_1_nov2019.pdf"; name="Officers Hand Book 2016.pdf" }
    @{ url="images/stories/acts/manualofdepartmentalenquriry_nov2019.pdf"; name="Manual of Departmental Enquiry 2019.pdf" }
    @{ url="images/stories/acts/Pay and Accounts office PaO Manual-compressed.pdf"; name="Pay and Accounts Office (PAO) Manual.pdf" }
    @{ url="images/stories/acts/maharashtra_akasmik_kharcha_niyam_1965.pdf"; name="Maharashtra Akasmik Kharcha Niyam 1965.pdf" }
    @{ url="images/stories/acts/manual_office_procedure_purchase_of_store.pdf"; name="Manual of Office Procedure - Purchase of Stores.pdf" }
    @{ url="images/stories/acts/genera_condition_of_service_1981.pdf"; name="General Conditions of Service 1981.pdf" }
    @{ url="images/stories/acts/salary_nov2019.pdf"; name="Salary Rules 2019.pdf" }
    @{ url="images/stories/acts/treasury_accounting.pdf"; name="Treasury Accounting.pdf" }
    @{ url="images/stories/acts/GR_BK_I.pdf"; name="GR Book I.pdf" }
    @{ url="images/stories/acts/GR_BK_II_1.pdf"; name="GR Book II.pdf" }
    @{ url="images/stories/acts/koshagar_niyam.pdf"; name="Koshagar Niyam (Marathi).pdf" }
    @{ url="images/stories/acts/maharashtra_koshagar_niyampustika.pdf"; name="Maharashtra Koshagar Niyampustika.pdf" }
    @{ url="images/stories/acts/dat_constitution.pdf"; name="DAT Constitution.pdf" }
    @{ url="images/stories/acts/datswa.pdf"; name="DATSWA.pdf" }
    @{ url="images/stories/acts/deputation_suspension_981.pdf"; name="Deputation and Suspension 1981.pdf" }
    @{ url="images/stories/acts/grno_csp6_1088_2512_industry_dated_02011992.pdf"; name="GR Industry 02-01-1992.pdf" }
    @{ url="images/stories/acts/human_application_17102019.pdf"; name="Human Resource Application 17-10-2019.pdf" }
    @{ url="images/stories/acts/the_bombay_stamp_act_1958.pdf"; name="Bombay Stamp Act 1958.pdf" }
    @{ url="images/stories/acts/rules_manuals_21.pdf"; name="Rules and Manuals 21.pdf" }
    @{ url="images/stories/acts/rules_manuals_22.pdf"; name="Rules and Manuals 22.pdf" }
)

$forms = @(
    @{ url="images/stories/download/gpf_1.pdf"; name="GPF Form 1.pdf" }
    @{ url="images/stories/download/gpf_2.pdf"; name="GPF Form 2.pdf" }
    @{ url="images/stories/download/gpf_5.pdf"; name="GPF Form 5.pdf" }
    @{ url="images/stories/download/gpf_refundable.pdf"; name="GPF Refundable Advance Form.pdf" }
    @{ url="images/stories/download/gpf_non_refundable.pdf"; name="GPF Non-Refundable Advance Form.pdf" }
    @{ url="images/stories/download/hba.pdf"; name="HBA Application Form.pdf" }
    @{ url="images/stories/download/mca.pdf"; name="MCA Application Form.pdf" }
    @{ url="images/stories/download/mfas_application_form.pdf"; name="MFAS Application Form.pdf" }
    @{ url="images/stories/download/fa.pdf"; name="FA Form.pdf" }
    @{ url="images/stories/download/el.pdf"; name="EL Form (Earned Leave).pdf" }
    @{ url="images/stories/download/medical_reimbursement_new_dated_250912.pdf"; name="Medical Reimbursement Form.pdf" }
    @{ url="images/stories/download/matta_va_dayittva.pdf"; name="Matta va Dayittva Form.pdf" }
    @{ url="images/stories/download/charge_transfer_certificate_gaz_officer_gen_93_m.pdf"; name="Charge Transfer Certificate (Gazetted Officer).pdf" }
    @{ url="images/stories/download/charge_transfer_certificate_non_gaz_officer.pdf"; name="Charge Transfer Certificate (Non-Gazetted Officer).pdf" }
    @{ url="images/stories/download/annexure_29_dated_250612.pdf"; name="Annexure 29.pdf" }
    @{ url="images/stories/download/form_mtr_45a_dated_250612.pdf"; name="MTR 45A Form.pdf" }
    @{ url="images/stories/download/m.a.c._exam_application_form.pdf"; name="MAC Exam Application Form.pdf" }
    @{ url="images/stories/download/passport_download_form.pdf"; name="Passport Application Form.pdf" }
    @{ url="images/stories/download/malmatta_kharedi_approval.pdf"; name="Malmatta Kharedi Approval Form.pdf" }
    @{ url="images/stories/circular/2016/transfer_app_2016.pdf"; name="Transfer Application 2016.pdf" }
    @{ url="images/stories/circular/budget_estimation_form.pdf"; name="Budget Estimation Form.pdf" }
    @{ url="images/stories/circular/promotion_option_form.pdf"; name="Promotion Option Form.pdf" }
    @{ url="images/stories/exam/new_prt_exam_form_date_19032012.pdf"; name="PRT Exam Form (New).pdf" }
    @{ url="images/stories/exam/old_prt_exam_form_date_19032012.pdf"; name="PRT Exam Form (Old).pdf" }
    @{ url="images/stories/forms/option_for_posting_of_probationers.pdf"; name="Option for Posting of Probationers.pdf" }
    @{ url="images/stories/forms/option_form_regarding_direct_recruitment.pdf"; name="Option Form for Direct Recruitment.pdf" }
    @{ url="images/stories/upload/employeecorner/Computer_Adv_Checklist_compressed.pdf"; name="Computer Advance Checklist.pdf" }
    @{ url="images/stories/upload/employeecorner/HBA_Checklist_compressed.pdf"; name="HBA Checklist.pdf" }
    @{ url="images/stories/upload/employeecorner/Motor_Cycle_Adv_Check_List_compressed.pdf"; name="Motor Cycle Advance Checklist.pdf" }
)

$pensionForms = @(
    @{ url="images/stories/pension/form1.pdf"; name="Pension Form 1.pdf" }
    @{ url="images/stories/pension/form2.pdf"; name="Pension Form 2.pdf" }
    @{ url="images/stories/pension/form3.pdf"; name="Pension Form 3.pdf" }
    @{ url="images/stories/pension/form4.pdf"; name="Pension Form 4.pdf" }
    @{ url="images/stories/pension/form5.pdf"; name="Pension Form 5.pdf" }
    @{ url="images/stories/pension/deptdatasheet.pdf"; name="Department Data Sheet.pdf" }
    @{ url="images/stories/pension/life_certificate.pdf"; name="Life Certificate.pdf" }
)

Write-Host "=== MAHAKOSH BOOKS ==="
foreach ($b in $books) {
    Download-PDF "MAHAKOSH BOOKS" ($base + $b.url) $b.name
}
Write-Host ""
Write-Host "=== MAHAKOSH FORMS ==="
foreach ($f in $forms) {
    Download-PDF "MAHAKOSH FORMS" ($base + $f.url) $f.name
}
Write-Host ""
Write-Host "=== MAHAKOSH PENSION FORMS ==="
foreach ($pf in $pensionForms) {
    Download-PDF "MAHAKOSH PENSION FORMS" ($base + $pf.url) $pf.name
}

Write-Host ""
Write-Host "=== SUMMARY ==="
foreach ($sub in @("MAHAKOSH BOOKS", "MAHAKOSH FORMS", "MAHAKOSH PENSION FORMS")) {
    $folder = Join-Path $root $sub
    if (Test-Path $folder) {
        $files = Get-ChildItem $folder -File
        $total = ($files | Measure-Object -Property Length -Sum).Sum
        Write-Host "$sub : $($files.Count) files, $([math]::Round($total/1MB,1)) MB"
    }
}
