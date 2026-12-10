package com.meditrack.app.util

import com.meditrack.app.data.MedicineEntity

/**
 * Generates a personalised, medicine-specific disposal suggestion.
 *
 * Logic uses two signals:
 *  1. medicineType  — determines the physical disposal method (e.g. sharps bin, pharmacy)
 *  2. medicine name — catches high-risk drug classes by keyword (opioids, cytotoxics,
 *                     hormones, antibiotics) and upgrades the urgency and guidance accordingly
 */
object DisposalSuggestionEngine {

    enum class Urgency { CRITICAL, HIGH, MEDIUM, NORMAL }

    data class DisposalSuggestion(
        val urgency: Urgency,
        val urgencyLabel: String,           // e.g. "⚠️ Critical — Pharmacy Return Required"
        val recommendedMethod: String,      // primary action
        val reason: String,                 // why this method for this medicine
        val steps: List<String>,            // numbered personalised steps
        val doNots: List<String>,           // specific warnings for this medicine/type
        val environmentalNote: String,      // SDG / environmental impact note
        val isPharmacyReturnRequired: Boolean
    )

    fun suggest(medicine: MedicineEntity, daysUntilExpiry: Int?): DisposalSuggestion {
        val type  = medicine.medicineType.lowercase()
        val name  = medicine.name.lowercase()

        // ── Detect high-risk drug classes by name keyword ──────────────────────
        val isOpioid       = name.containsAny("morphine","oxycodone","codeine","fentanyl",
                                               "tramadol","buprenorphine","methadone","hydrocodone")
        val isCytotoxic    = name.containsAny("methotrexate","cyclophosphamide","tamoxifen",
                                               "capecitabine","fluorouracil","imatinib","chemotherapy")
        val isHormone      = name.containsAny("oestrogen","estrogen","testosterone","progesterone",
                                               "levothyroxine","thyroxine","hrt","contraceptive",
                                               "dexamethasone","prednisolone","hydrocortisone","steroid")
        val isAntibiotic   = name.containsAny("amoxicillin","penicillin","ciprofloxacin","metronidazole",
                                               "azithromycin","clarithromycin","doxycycline","erythromycin",
                                               "trimethoprim","nitrofurantoin","cephalexin","flucloxacillin")
        val isInsulin      = name.containsAny("insulin","lantus","novorapid","levemir","humalog","humulin")
        val isAntipsychotic= name.containsAny("quetiapine","risperidone","olanzapine","clozapine",
                                               "haloperidol","aripiprazole","lithium")
        val isControlled   = isOpioid || isAntipsychotic ||
                             name.containsAny("diazepam","lorazepam","alprazolam","clonazepam",
                                              "zopiclone","zolpidem","temazepam","nitrazepam")

        // ── Determine urgency ─────────────────────────────────────────────────
        val urgency = when {
            isOpioid || isCytotoxic || isControlled -> Urgency.CRITICAL
            isHormone || isAntibiotic               -> Urgency.HIGH
            type.contains("inject") || type.contains("sharp") || isInsulin -> Urgency.HIGH
            type.contains("inhaler")                -> Urgency.MEDIUM
            daysUntilExpiry != null && daysUntilExpiry < 0 -> Urgency.HIGH
            else                                    -> Urgency.NORMAL
        }

        val urgencyLabel = when (urgency) {
            Urgency.CRITICAL -> "🚨  Critical — Pharmacy Return Only"
            Urgency.HIGH     -> "⚠️  High Priority — Dispose Promptly"
            Urgency.MEDIUM   -> "🔶  Take to Pharmacy"
            Urgency.NORMAL   -> "✅  Standard At-Home Disposal"
        }

        val pharmacyRequired = urgency == Urgency.CRITICAL ||
                               urgency == Urgency.MEDIUM   ||
                               type.contains("liquid")     ||
                               type.contains("inhaler")

        // ── Build type-specific steps ─────────────────────────────────────────
        val (method, reason, steps, doNots, envNote) = when {

            // --- Opioids & controlled drugs ---
            isOpioid || isControlled -> DisposalParts(
                method  = "Pharmacy Drop-Off (legally required for controlled substances)",
                reason  = "${medicine.name} is a controlled or high-dependency medicine. " +
                          "Home disposal is not safe — it must be returned to a pharmacist " +
                          "who will document and destroy it under regulatory supervision.",
                steps   = listOf(
                    "Keep ${medicine.name} in its original labelled packaging — do NOT remove tablets from blister packs",
                    "Take it directly to any pharmacy or GP surgery. No appointment needed",
                    "Tell the pharmacist you have unused controlled medication to dispose of",
                    "The pharmacist will log the quantity and place it in a secure pharmaceutical waste container",
                    "Ask for a receipt or confirmation if available for your records"
                ),
                doNots  = listOf(
                    "NEVER flush ${medicine.name} — it passes through sewage treatment unchanged and enters rivers",
                    "NEVER put in household bin — accessible to anyone who searches waste",
                    "NEVER give to another person — illegal under the Misuse of Drugs Act",
                    "NEVER attempt to destroy it yourself (e.g. burning, dissolving)"
                ),
                envNote = "Opioids detected in watercourses affect fish behaviour and have been found in tap water worldwide. Pharmacy return eliminates this risk entirely."
            )

            // --- Cytotoxic / chemotherapy drugs ---
            isCytotoxic -> DisposalParts(
                method  = "Pharmacy or Hospital Pharmacy (specialist cytotoxic waste stream)",
                reason  = "${medicine.name} is a cytotoxic drug — it damages or kills cells. " +
                          "Even small amounts are hazardous to people handling the waste and to the environment.",
                steps   = listOf(
                    "Do not open or handle tablets without gloves — cytotoxic particles are absorbed through skin",
                    "Return sealed packaging directly to the dispensing hospital pharmacy",
                    "If unavailable, take to any pharmacy and clearly state it is a cytotoxic medicine",
                    "The pharmacy will route it to specialist high-temperature incineration (≥1200°C)"
                ),
                doNots  = listOf(
                    "NEVER put in household waste — classified as hazardous waste under the Basel Convention",
                    "NEVER crush or break tablets",
                    "NEVER flush or pour down any drain"
                ),
                envNote = "Cytotoxic compounds are persistent environmental contaminants. Even at nanogram concentrations they affect aquatic organisms' DNA."
            )

            // --- Hormone medicines ---
            isHormone -> DisposalParts(
                method  = "Pharmacy Drop-Off (endocrine disruption risk)",
                reason  = "${medicine.name} contains or affects hormones. Oestrogens and synthetic " +
                          "steroids are known endocrine disruptors — they cause reproductive abnormalities " +
                          "in aquatic wildlife at extremely low concentrations.",
                steps   = listOf(
                    "Keep ${medicine.name} in its original packaging with the label intact",
                    "Take to any pharmacy for pharmaceutical waste disposal",
                    "If it is a cream or gel, do not squeeze it down the sink — seal the tube and return it",
                    "For patches (e.g. HRT patches): fold sticky sides together first, then return to pharmacy"
                ),
                doNots  = listOf(
                    "NEVER flush or pour down the sink — sewage treatment does not remove steroid hormones",
                    "NEVER put hormone gels or creams in the recycling",
                    "NEVER leave open containers where children or pets can contact the residue"
                ),
                envNote = "Natural and synthetic oestrogens from improperly disposed HRT and contraceptives are the primary cause of intersex fish documented in UK rivers."
            )

            // --- Antibiotics ---
            isAntibiotic -> DisposalParts(
                method  = "Pharmacy Drop-Off (antimicrobial resistance risk)",
                reason  = "${medicine.name} is an antibiotic. Antibiotic residues in waterways drive " +
                          "antimicrobial resistance (AMR) — one of the WHO's top global health threats.",
                steps   = listOf(
                    "Return ${medicine.name} sealed in its original packaging to any pharmacy",
                    "If a few loose tablets remain, mix with coffee grounds in a sealed bag and place in household waste as a last resort",
                    "Do not crush or dissolve tablets before disposal"
                ),
                doNots  = listOf(
                    "NEVER pour liquid antibiotics down the drain",
                    "NEVER complete a half-finished course speculatively — take what is prescribed, then return the rest",
                    "NEVER flush — antibiotic residues in rivers select for resistant bacteria in the environment"
                ),
                envNote = "Antibiotic-resistant bacteria bred in contaminated water sources now cause 1.3 million deaths/year globally (WHO 2022). Proper disposal is a direct public health action."
            )

            // --- Sharps / injectables / insulin ---
            type.contains("inject") || type.contains("sharp") || isInsulin -> DisposalParts(
                method  = "Sharps Bin — return to GP/pharmacy when ¾ full",
                reason  = "${medicine.name} requires a puncture-proof sharps container. Loose needles " +
                          "in household waste cause needle-stick injuries that can transmit bloodborne infections.",
                steps   = listOf(
                    "Place each used needle directly into an approved yellow sharps bin immediately after use — recap only with one hand if absolutely necessary",
                    "Never fill the sharps bin beyond the fill line (¾ full)",
                    "Seal the lid firmly when full",
                    "Return the sealed bin to your GP surgery, pharmacy, or council household waste site",
                    "Request a replacement bin at the same time — most GPs and pharmacies provide them free"
                ),
                doNots  = listOf(
                    "NEVER put loose needles or syringes in household waste or recycling",
                    "NEVER re-cap a needle with two hands — use the single-hand scoop method only",
                    "NEVER overfill a sharps bin — loose items can escape when it is sealed"
                ),
                envNote = "Needle-stick injuries to waste workers and the public are entirely preventable. A sealed sharps bin costs less than the NHS treatment cost of a single needle-stick incident."
            )

            // --- Inhalers ---
            type.contains("inhaler") -> DisposalParts(
                method  = "Pharmacy Drop-Off (pressurised canister — do not bin)",
                reason  = "${medicine.name} is a pressurised metered-dose inhaler. The metal canister " +
                          "contains HFC propellant gases with a global warming potential up to 1,430× that of CO₂.",
                steps   = listOf(
                    "Take the whole inhaler (mouthpiece, canister, and spacer if present) to any pharmacy",
                    "Many pharmacies participate in the GSK 'Complete the Cycle' recycling scheme — ask at the counter",
                    "Do not attempt to empty or puncture the canister",
                    "If the inhaler is empty: still return it — residual propellant remains inside"
                ),
                doNots  = listOf(
                    "NEVER put pressurised inhalers in household waste — fire and explosion hazard during compaction",
                    "NEVER incinerate at home",
                    "NEVER puncture or crush the canister"
                ),
                envNote = "A single pMDI inhaler has the same greenhouse gas impact as a 290km car journey. Returning it for recycling recovers the propellant and prevents this emission."
            )

            // --- Liquid medicines ---
            type.contains("liquid") || type.contains("syrup") || type.contains("solution") -> DisposalParts(
                method  = "Pharmacy Drop-Off (never pour down drain)",
                reason  = "${medicine.name} is a liquid medicine. Liquids disperse instantly in water " +
                          "and are the hardest pharmaceutical waste type to remove from the water supply.",
                steps   = listOf(
                    "Keep ${medicine.name} sealed in its original bottle",
                    "Return the sealed bottle to any pharmacy — they accept all liquid medicines for free",
                    "If pharmacy return is not possible: mix with cat litter or sawdust in a sealed container and place in household waste",
                    "Never remove the label — pharmacies need it to identify the substance"
                ),
                doNots  = listOf(
                    "NEVER pour down the sink, toilet, or any drain",
                    "NEVER mix with other liquids",
                    "NEVER pour into soil or garden"
                ),
                envNote = "Liquid medicines pass through sewage treatment at up to 60% efficiency — meaning 40% reaches rivers unchanged. Pharmacy return keeps them out of the water cycle entirely."
            )

            // --- Patches ---
            type.contains("patch") -> DisposalParts(
                method  = "Fold sticky-side in, seal in a bag, then pharmacy or household bin",
                reason  = "${medicine.name} is a transdermal patch. Used patches still contain up to 50% " +
                          "of the original drug dose and can be accidentally absorbed through skin contact.",
                steps   = listOf(
                    "Fold the patch in half with the sticky side facing inward — this seals the remaining drug inside",
                    "Place the folded patch in a sealed zip-lock bag",
                    "Return to pharmacy for best practice, or place the sealed bag in household waste",
                    "Wash your hands thoroughly after handling used patches"
                ),
                doNots  = listOf(
                    "NEVER flush patches down the toilet",
                    "NEVER leave used patches where children, pets, or others could pick them up",
                    "NEVER put unfolded patches directly in the bin"
                ),
                envNote = "Fentanyl and other opioid patches found in riverbeds have caused deaths in wildlife. Folding and sealing is the single most important step for patch disposal."
            )

            // --- Creams / ointments ---
            type.contains("cream") || type.contains("ointment") || type.contains("gel") -> DisposalParts(
                method  = "Sealed in bag → household bin (or pharmacy for hormonal creams)",
                reason  = "Most topical creams can go in household waste if sealed. However, " +
                          "${medicine.name} should be checked — hormone-based creams (HRT, steroids) " +
                          "require pharmacy return due to endocrine disruption risk.",
                steps   = listOf(
                    "Keep the cream in its original sealed tube or pot",
                    "If it is a hormone-based cream (HRT, steroid): take to pharmacy — do not bin",
                    "For other creams: place the sealed tube in a zip-lock bag and put in household waste",
                    "Do not squeeze tube contents into the sink or down a drain"
                ),
                doNots  = listOf(
                    "NEVER rinse tubes into the sink",
                    "NEVER put hormone gels or steroid creams in household waste"
                ),
                envNote = "Steroid creams are persistent in soil and water. Even small residue amounts affect hormone-sensitive organisms in the environment."
            )

            // --- Eye / ear / nose drops ---
            type.contains("drop") -> DisposalParts(
                method  = "Sealed bottle → household bin, or pharmacy return",
                reason  = "${medicine.name} is a drop preparation. The small volume means household " +
                          "bin disposal is acceptable if the bottle is tightly capped and sealed in a bag.",
                steps   = listOf(
                    "Cap the bottle tightly",
                    "Place in a small zip-lock bag",
                    "Put in household waste bin, or return to pharmacy for responsible disposal",
                    "Do not share with others — risk of cross-contamination"
                ),
                doNots  = listOf(
                    "NEVER use beyond the 28-day open date printed on the packaging",
                    "NEVER pour contents down the drain",
                    "NEVER share eye or ear drops"
                ),
                envNote = "Many eye drop preservatives (e.g. benzalkonium chloride) are toxic to aquatic invertebrates. Pharmacy return is the most responsible route."
            )

            // --- Default: Tablet / Capsule ---
            else -> DisposalParts(
                method  = "Mix with undesirable material, seal, household bin (or pharmacy)",
                reason  = "${medicine.name} is a solid oral medicine. The standard home disposal " +
                          "method is safe when done correctly — mixing prevents accidental ingestion " +
                          "and deters scavenging.",
                steps   = listOf(
                    "Remove ${medicine.name} from its original packaging",
                    "Mix the tablets or capsules with an undesirable material: coffee grounds, soil, or cat litter",
                    "Place the mixture in a sealed zip-lock bag or container with a lid",
                    "Scratch out or cover your personal details on the original packaging",
                    "Place the sealed bag in your household general waste bin",
                    "Alternatively — and preferably — return the packaging to any pharmacy for free"
                ),
                doNots  = listOf(
                    "NEVER flush ${medicine.name} down the toilet or sink",
                    "NEVER put loose tablets directly in the bin without concealing them",
                    "NEVER give leftover ${medicine.name} to another person"
                ),
                envNote = "Pharmaceutical compounds from improperly disposed tablets have been detected in groundwater across the UK. The mix-and-seal method significantly reduces this risk."
            )
        }

        return DisposalSuggestion(
            urgency                  = urgency,
            urgencyLabel             = urgencyLabel,
            recommendedMethod        = method,
            reason                   = reason,
            steps                    = steps,
            doNots                   = doNots,
            environmentalNote        = envNote,
            isPharmacyReturnRequired = pharmacyRequired
        )
    }

    // Helper to avoid verbose repeated .contains() calls
    private fun String.containsAny(vararg keywords: String) =
        keywords.any { this.contains(it, ignoreCase = true) }

    // Internal data holder to keep the when-branches readable
    private data class DisposalParts(
        val method: String,
        val reason: String,
        val steps: List<String>,
        val doNots: List<String>,
        val envNote: String
    )
}
