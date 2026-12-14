package com.meditrack.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meditrack.app.ui.components.MediCard
import com.meditrack.app.ui.theme.*

// ── Data models ───────────────────────────────────────────────────────────────

private data class WasteCategory(
    val colorHex: Color,
    val bagLabel: String,
    val categoryName: String,
    val whoCode: String,
    val examples: List<String>,
    val treatments: List<String>,
    val segregationRule: String,
    val storageMax: String,
    val regulatoryNote: String
)

private data class TreatmentTech(
    val icon: String,
    val name: String,
    val suitableFor: String,
    val temperature: String,
    val efficiency: String,
    val howItWorks: String,
    val limitations: String
)

private data class SafetyProtocol(
    val step: String,
    val title: String,
    val detail: String
)

// ── WHO Waste Categories ──────────────────────────────────────────────────────

private val WASTE_CATEGORIES = listOf(
    WasteCategory(
        colorHex = Color(0xFFE53935),
        bagLabel = "RED BAG",
        categoryName = "Infectious / Microbiological Waste",
        whoCode = "WHO Category A",
        examples = listOf(
            "Cultures and stocks of infectious agents from labs",
            "Waste from isolation wards (patient excreta, bedding)",
            "Blood and blood products (bags, tubing)",
            "Used dressings, bandages, swabs, wound drainage",
            "Discarded diagnostic specimens"
        ),
        treatments = listOf(
            "Autoclaving (134°C, 18 min) followed by shredding",
            "High-temperature incineration (≥850°C)",
            "Microwave treatment then shredding and sanitary landfill"
        ),
        segregationRule = "Collect in red biohazard bags. Double-bag if contents are liquid. Never compact or mix with any other waste stream.",
        storageMax = "48 hours in summer, 72 hours in winter at room temperature. Refrigerated storage up to 7 days.",
        regulatoryNote = "WHO Safe Management of Healthcare Waste (2nd ed.) — classified as 'hazardous'. CDC Category A transport packaging required for air transport."
    ),
    WasteCategory(
        colorHex = Color(0xFFFDD835),
        bagLabel = "YELLOW BAG",
        categoryName = "Pharmaceutical & Chemical Waste",
        whoCode = "WHO Category B / Hazardous Chemical",
        examples = listOf(
            "Expired, unused or contaminated medicines (all types)",
            "Vaccines and immunological products",
            "Cytotoxic and cytostatic drugs",
            "Disinfectants (phenolics, glutaraldehydes, bleach)",
            "Solvents, formaldehyde, mercury-containing equipment",
            "X-ray developing chemicals, batteries"
        ),
        treatments = listOf(
            "High-temperature incineration in rotary kilns (≥1200°C for cytotoxics)",
            "Chemical neutralisation for acids/alkalis before sewer discharge",
            "Encapsulation in concrete or plastic for low-risk chemical waste",
            "Return to manufacturer via reverse logistics (preferred for cytotoxics)"
        ),
        segregationRule = "Yellow rigid containers for chemical liquids. Yellow bags for solid pharmaceutical waste. Cytotoxics must be clearly labelled and kept separate from other pharmaceutical waste.",
        storageMax = "72 hours on-site. Cytotoxics require dedicated locked storage. Never store with food, flammables, or oxidisers.",
        regulatoryNote = "Basel Convention — international movement requires documented prior informed consent. EU Directive 2008/98/EC classifies as hazardous. India BMW Rules 2016 — yellow bag mandatory."
    ),
    WasteCategory(
        colorHex = Color(0xFF1565C0),
        bagLabel = "BLUE / WHITE RIGID BOX",
        categoryName = "Sharps Waste",
        whoCode = "WHO Category C",
        examples = listOf(
            "Hypodermic needles (used and unused)",
            "Syringes with needles attached",
            "Surgical scalpels and blades",
            "Lancets, trocars, stitch cutters",
            "Broken glass from ampoules and vials",
            "Capillary tubes, pipettes"
        ),
        treatments = listOf(
            "Autoclaving followed by shredding or needle destruction",
            "Chemical disinfection + encapsulation",
            "Direct incineration (preferred — no prior treatment needed)",
            "Needle destroyers (burn needle tip electrically, capsule retained)"
        ),
        segregationRule = "Must go into a puncture-proof, leak-proof rigid container immediately at point of generation. Never recap needles with two hands. Fill only to ¾ capacity then seal.",
        storageMax = "Until ¾ full, then seal and collect. Never overfill. Sharps bins must not be left open unattended in clinical areas.",
        regulatoryNote = "UK HTM 07-01: sharps bins must meet BS 7320 / UN 3291 standard. OSHA Bloodborne Pathogens Standard (US). WHO estimates 16 billion injections/year — improper disposal a leading cause of hepatitis B/C transmission."
    ),
    WasteCategory(
        colorHex = Color(0xFFE65100),
        bagLabel = "ORANGE BAG",
        categoryName = "Anatomical / Pathological Waste",
        whoCode = "WHO Category D",
        examples = listOf(
            "Human tissues, organs, body parts from surgery",
            "Placentas",
            "Foetal remains",
            "Animal carcasses from medical research",
            "Biopsy material"
        ),
        treatments = listOf(
            "High-temperature incineration ONLY (≥850°C, secondary chamber ≥1100°C)",
            "Deep burial in designated licensed sites (low-resource settings only)",
            "Alkaline hydrolysis (aquamation) — licensed in some jurisdictions"
        ),
        segregationRule = "Orange bags, clearly labelled 'Anatomical Waste'. Must never be autoclaved — the contents require dignified and complete destruction. Must not be compacted.",
        storageMax = "24 hours at room temperature. Refrigerated storage up to 72 hours. Must never be stored alongside food or in public areas.",
        regulatoryNote = "Human tissue: subject to Human Tissue Act 2004 (UK). Special requirements for consent and documentation. Religious and cultural considerations must be observed where applicable."
    ),
    WasteCategory(
        colorHex = Color(0xFF6A1B9A),
        bagLabel = "PURPLE / LILAC BAG",
        categoryName = "Cytotoxic / Cytostatic Waste",
        whoCode = "WHO Category B — Highest Hazard Subgroup",
        examples = listOf(
            "Unused or partially used chemotherapy drugs",
            "Contaminated PPE worn during chemo administration",
            "Excreta from patients receiving chemotherapy (within 48hrs of treatment)",
            "Spill cleanup materials from cytotoxic drugs",
            "Vials, syringes, IV tubing used for chemotherapy"
        ),
        treatments = listOf(
            "Dedicated high-temperature incineration ≥1200°C (non-negotiable)",
            "Never autoclaved — heat does not destroy cytotoxic compounds",
            "Specialist cytotoxic waste contractor collection only"
        ),
        segregationRule = "Purple/lilac bags or rigid purple containers. Never mix with any other waste. All items must be labelled CYTOTOXIC WASTE with date, ward, and quantity. Full audit trail required.",
        storageMax = "Locked, dedicated cytotoxic waste storage. Maximum 7 days on-site. Must be collected by licensed specialist contractor with manifest documentation.",
        regulatoryNote = "COSHH Regulations (UK). Carriage of Dangerous Goods (CDG) regulations for transport. Oncology ward staff must receive annual training in cytotoxic waste handling."
    ),
    WasteCategory(
        colorHex = Color(0xFF43A047),
        bagLabel = "GREEN / BLACK BAG",
        categoryName = "General / Non-Hazardous Waste",
        whoCode = "WHO Category E — Non-Hazardous",
        examples = listOf(
            "Packaging from non-clinical areas (cardboard, paper)",
            "Food waste from staff areas and non-infectious wards",
            "Office waste",
            "Flowers and garden waste",
            "Cleaning waste not in contact with patients"
        ),
        treatments = listOf(
            "Standard municipal solid waste collection",
            "Composting for food and garden waste",
            "Recycling for paper, cardboard, clean plastic",
            "Energy recovery (incineration with energy capture)"
        ),
        segregationRule = "Must be verified completely free of any clinical, pharmaceutical, or infectious contamination before placement in general waste. Any doubt → treat as clinical waste.",
        storageMax = "Standard municipal collection schedule. No special temperature requirements.",
        regulatoryNote = "Approximately 80% of healthcare waste is general waste. Proper segregation prevents contamination of this stream and reduces overall hazardous waste volume and cost."
    )
)

// ── Treatment Technologies ────────────────────────────────────────────────────

private val TREATMENT_TECHNOLOGIES = listOf(
    TreatmentTech(
        icon = "🔥",
        name = "High-Temperature Incineration",
        suitableFor = "All hazardous waste categories — mandatory for cytotoxics, anatomical, infectious",
        temperature = "Primary chamber: 850–900°C  |  Secondary chamber: 1050–1200°C",
        efficiency = "Reduces volume by 90%, weight by 75%. Destroys all pathogens and most chemical compounds.",
        howItWorks = "Waste is loaded into the primary combustion chamber. The primary chamber burns the bulk material at 850°C. Hot gases pass into the secondary chamber at ≥1050°C, destroying dioxins, furans, and remaining organic compounds. Modern plants include flue gas treatment (scrubbers, filters) to meet emission standards.",
        limitations = "High capital and operating cost. Flue gas management essential. Not suitable for mercury, halogens, or large volumes of plastics without proper flue gas treatment."
    ),
    TreatmentTech(
        icon = "♨️",
        name = "Autoclaving (Steam Sterilisation)",
        suitableFor = "Infectious waste, sharps after needle destruction, lab waste. NOT for chemical, cytotoxic, or anatomical waste.",
        temperature = "134°C at 2 bar pressure for 18 minutes (porous load cycle)",
        efficiency = "Achieves sterility assurance level (SAL) of 10⁻⁶ — kills all vegetative bacteria, fungi, viruses, and most spores.",
        howItWorks = "Saturated steam under pressure penetrates waste load. Heat denatures proteins in microbial cells, causing irreversible inactivation. After autoclaving, waste is shredded and sent to landfill or energy recovery.",
        limitations = "Cannot treat pharmaceutical, chemical, or cytotoxic waste. Cannot achieve deep penetration in dense, dry loads. Requires validation and regular biological indicator testing."
    ),
    TreatmentTech(
        icon = "⚡",
        name = "Microwave Treatment",
        suitableFor = "Infectious waste and sharps. Used widely in smaller facilities and low-resource settings.",
        temperature = "95–100°C internal temperature sustained for defined hold time",
        efficiency = "Achieves 6-log reduction in test organisms when validated correctly.",
        howItWorks = "Waste is shredded first, then moistened if necessary. High-frequency microwave energy (2450 MHz) heats water molecules within microbial cells, causing thermal destruction. The treated, shredded output goes to landfill.",
        limitations = "Less effective for large volumes or dense materials. Requires pre-shredding (creates bioaerosol risk). Not suitable for liquid waste, volatile chemicals, or radioactive material."
    ),
    TreatmentTech(
        icon = "🧪",
        name = "Chemical Disinfection",
        suitableFor = "Liquid infectious waste, blood, body fluids, lab effluents. Not for solid waste.",
        temperature = "Room temperature (20–25°C) with appropriate contact time",
        efficiency = "Chlorine-based: 5-log reduction with 2000 ppm free chlorine at 30 min contact. Glutaraldehyde: 2% solution, 10 hours for high-level disinfection.",
        howItWorks = "Chemical agent is added to liquid waste in a designated treatment tank. After the required contact time, pH is adjusted to 6–9 and the treated liquid is discharged to sewer under licence. Solid residue, if any, is collected for incineration.",
        limitations = "Only for liquid waste. Treated effluent still requires sewer discharge licence. Some disinfectants are themselves hazardous waste. Chlorine-based agents produce trihalomethanes."
    ),
    TreatmentTech(
        icon = "🌊",
        name = "Effluent Treatment Plant (ETP)",
        suitableFor = "Liquid pharmaceutical waste from manufacturing, labs, and hospital pharmacy wastewater.",
        temperature = "Biological stage: 20–35°C  |  Physico-chemical stage: ambient",
        efficiency = "Multi-stage treatment removes BOD (>95%), COD (>90%), suspended solids (>95%), and reduces API concentrations to <0.1 µg/L for most compounds.",
        howItWorks = "Stage 1 — Screening and equalisation. Stage 2 — Physico-chemical: coagulation, flocculation, sedimentation. Stage 3 — Biological: activated sludge removes organic load. Stage 4 — Tertiary: sand filtration, activated carbon adsorption for API removal. Stage 5 — Disinfection: UV or chlorination. Treated water discharged to sewer or reused.",
        limitations = "High capital cost. Does not remove all APIs effectively — particularly lipophilic compounds and endocrine disruptors. Sludge from ETP is itself hazardous waste requiring incineration."
    ),
    TreatmentTech(
        icon = "🏔️",
        name = "Engineered Sanitary Landfill",
        suitableFor = "Treated, non-hazardous residues only. Never for untreated pharmaceutical or infectious waste.",
        temperature = "Ambient (no temperature treatment — passive process)",
        efficiency = "Not a treatment method — a final disposal route for pre-treated, non-hazardous waste residues.",
        howItWorks = "Lined cells with leachate collection systems prevent contamination of groundwater. Waste is compacted in layers and covered with soil daily. Landfill gas (methane + CO₂) is captured for energy recovery. Engineered liner: compacted clay + HDPE geomembrane + drainage layer.",
        limitations = "Pharmaceutical waste must NEVER be sent to landfill without prior treatment. WHO and Basel Convention explicitly prohibit direct landfill disposal of hazardous pharmaceutical waste."
    ),
    TreatmentTech(
        icon = "🔮",
        name = "Encapsulation / Inertisation",
        suitableFor = "Small quantities of pharmaceutical waste where incineration is not available (low-resource settings).",
        temperature = "Ambient — no heat required",
        efficiency = "Physically immobilises waste, preventing leaching into groundwater. Not a destruction method.",
        howItWorks = "Pharmaceutical waste (tablets, capsules, vials) is placed in a metal drum or plastic container. Portland cement, lime, or bituminous material is poured to fill the spaces and allowed to cure. The sealed block is disposed of in a controlled landfill site.",
        limitations = "Temporary solution only — does not destroy compounds. Not permitted for cytotoxics or controlled substances. WHO recommends only where high-temperature incineration is inaccessible."
    )
)

// ── Safety Protocols ──────────────────────────────────────────────────────────

private val SAFETY_PROTOCOLS = listOf(
    SafetyProtocol(
        step = "1",
        title = "Segregation at Point of Generation",
        detail = "Waste must be segregated into the correct colour-coded container at the moment it is generated — not later. This is the most critical step. Mixed waste must be treated as the most hazardous component present. Training all clinical staff in correct segregation is mandatory."
    ),
    SafetyProtocol(
        step = "2",
        title = "Personal Protective Equipment (PPE)",
        detail = "Minimum PPE for handling clinical waste: heavy-duty rubber gloves, plastic apron, and closed footwear. For cytotoxic waste: double gloves (inner nitrile, outer latex), full gown, eye protection, and FFP3 respirator. Never handle waste with torn or single-use gloves reused."
    ),
    SafetyProtocol(
        step = "3",
        title = "Container Labelling & Tracking",
        detail = "Every waste container must be labelled with: waste category, generating ward/department, date filled, and approximate weight. Cytotoxic and pharmaceutical waste require a consignment note tracking movement from generation to final disposal. Maintain records for minimum 3 years (UK requirement)."
    ),
    SafetyProtocol(
        step = "4",
        title = "Internal Storage & Collection Routes",
        detail = "Waste must not remain in clinical areas beyond 24 hours for infectious waste. Use designated internal collection routes — not public corridors or lifts used by patients. Wheeled bins must be covered and not overfilled. Waste stores must be lockable, ventilated, and regularly disinfected."
    ),
    SafetyProtocol(
        step = "5",
        title = "Spillage & Incident Response",
        detail = "Clinical waste spill: evacuate 2m radius, contain spill with absorbing material (not standard paper towels), apply 10,000 ppm hypochlorite solution for 10 minutes, collect in a clinical waste bag. Cytotoxic spill: use dedicated cytotoxic spill kit, follow written SOP, report to infection control. All incidents must be documented."
    ),
    SafetyProtocol(
        step = "6",
        title = "Staff Training Requirements",
        detail = "All staff generating, handling, or transporting clinical waste must receive initial training before handling waste and annual refresher training. Training records must be kept. Agency and bank staff must be trained before placement. Healthcare waste training should cover: segregation, PPE, emergency procedures, and legal responsibilities."
    )
)

// ── Main Screen ───────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HospitalWasteScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    // Per-section expand state
    var categoriesExpanded  by remember { mutableStateOf(true) }
    var technologiesExpanded by remember { mutableStateOf(false) }
    var safetyExpanded      by remember { mutableStateOf(false) }
    var regulatoryExpanded  by remember { mutableStateOf(false) }
    var resourcesExpanded   by remember { mutableStateOf(false) }

    var selectedCategoryIdx by remember { mutableIntStateOf(0) }
    var selectedTechIdx     by remember { mutableIntStateOf(-1) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Hospital Waste Management",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Clinical & Biomedical Waste Disposal",
                            fontSize = 12.sp,
                            color = MediumGray
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = WhiteBackground)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OffWhite)
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {

            // ── Hero banner ───────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A237E))
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column {
                    Text("🏥  Healthcare Waste Management", fontSize = 20.sp,
                        fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Complete reference for biomedical waste segregation, treatment " +
                        "technologies, safety protocols, and regulatory compliance.",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.80f),
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroBadge("6 Waste Categories")
                        HeroBadge("7 Treatment Technologies")
                        HeroBadge("WHO & NHS Standards")
                    }
                }
            }

            // ── Key statistic banner ──────────────────────────────────────────
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFE8EAF6)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text("📊", fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "The NHS generates approximately 156,000 tonnes of clinical waste per year. " +
                        "Globally, only 15% of healthcare waste is hazardous — but that 15% requires " +
                        "90% of waste management effort and cost.",
                        fontSize = 13.sp,
                        color = Color(0xFF1A237E),
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(modifier = Modifier.padding(horizontal = 16.dp)) {

                // ════════════════════════════════════════════════════════════════
                // SECTION 1 — WHO WASTE CATEGORIES
                // ════════════════════════════════════════════════════════════════
                SectionHeader(
                    title = "🗂  WHO Colour-Coded Waste Categories",
                    subtitle = "International classification system for biomedical waste",
                    expanded = categoriesExpanded,
                    onToggle = { categoriesExpanded = !categoriesExpanded }
                )

                AnimatedVisibility(visible = categoriesExpanded,
                    enter = expandVertically(), exit = shrinkVertically()) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))

                        // Category colour selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WASTE_CATEGORIES.forEachIndexed { idx, cat ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (selectedCategoryIdx == idx) cat.colorHex
                                            else cat.colorHex.copy(alpha = 0.30f)
                                        )
                                        .clickable { selectedCategoryIdx = idx },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${idx + 1}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Selected category detail card
                        WASTE_CATEGORIES.getOrNull(selectedCategoryIdx)?.let { cat ->
                            CategoryDetailCard(cat)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ════════════════════════════════════════════════════════════════
                // SECTION 2 — TREATMENT TECHNOLOGIES
                // ════════════════════════════════════════════════════════════════
                SectionHeader(
                    title = "⚙️  Treatment Technologies",
                    subtitle = "How healthcare waste is safely destroyed or rendered harmless",
                    expanded = technologiesExpanded,
                    onToggle = { technologiesExpanded = !technologiesExpanded }
                )

                AnimatedVisibility(visible = technologiesExpanded,
                    enter = expandVertically(), exit = shrinkVertically()) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        TREATMENT_TECHNOLOGIES.forEachIndexed { idx, tech ->
                            TechCard(
                                tech = tech,
                                expanded = selectedTechIdx == idx,
                                onToggle = {
                                    selectedTechIdx = if (selectedTechIdx == idx) -1 else idx
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ════════════════════════════════════════════════════════════════
                // SECTION 3 — SAFETY PROTOCOLS
                // ════════════════════════════════════════════════════════════════
                SectionHeader(
                    title = "🦺  Safety Protocols",
                    subtitle = "Step-by-step operational procedures for clinical waste handling",
                    expanded = safetyExpanded,
                    onToggle = { safetyExpanded = !safetyExpanded }
                )

                AnimatedVisibility(visible = safetyExpanded,
                    enter = expandVertically(), exit = shrinkVertically()) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        SAFETY_PROTOCOLS.forEach { protocol ->
                            SafetyCard(protocol)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ════════════════════════════════════════════════════════════════
                // SECTION 4 — REGULATORY FRAMEWORK
                // ════════════════════════════════════════════════════════════════
                SectionHeader(
                    title = "⚖️  Regulatory Framework",
                    subtitle = "Laws, standards and guidelines governing healthcare waste",
                    expanded = regulatoryExpanded,
                    onToggle = { regulatoryExpanded = !regulatoryExpanded }
                )

                AnimatedVisibility(visible = regulatoryExpanded,
                    enter = expandVertically(), exit = shrinkVertically()) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        MediCard {
                            RegulatoryEntry(
                                jurisdiction = "🌍 International — WHO",
                                title = "Safe Management of Wastes from Health-Care Activities",
                                edition = "2nd Edition (Chartier et al.)",
                                keyPoints = listOf(
                                    "Defines 8 categories of healthcare waste",
                                    "Colour-coding system adopted by most countries",
                                    "Hierarchy: Segregation → Collection → Storage → Transport → Treatment → Disposal",
                                    "Advocates for 'waste minimisation at source' as primary goal"
                                )
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = LightGray)
                            RegulatoryEntry(
                                jurisdiction = "🇬🇧 United Kingdom — NHS",
                                title = "Health Technical Memorandum 07-01",
                                edition = "HTM 07-01: Safe Management of Healthcare Waste",
                                keyPoints = listOf(
                                    "Mandatory for all NHS trusts and foundation trusts",
                                    "Waste duty of care: generators are responsible from cradle to grave",
                                    "Consignment notes required for all hazardous healthcare waste movements",
                                    "Sharps bins must comply with BS 7320 / UN 3291",
                                    "Annual reporting to Environment Agency via WM3 returns"
                                )
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = LightGray)
                            RegulatoryEntry(
                                jurisdiction = "🇮🇳 India — MoEFCC",
                                title = "Biomedical Waste Management Rules 2016",
                                edition = "Amended 2019",
                                keyPoints = listOf(
                                    "4-category colour-coded system (yellow, red, white/translucent, blue)",
                                    "Common biomedical waste treatment facilities (CBMWTFs) in every district",
                                    "Bar-coded bags mandatory for tracking",
                                    "GPS tracking of vehicles transporting biomedical waste",
                                    "Annual report submission to State Pollution Control Board"
                                )
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = LightGray)
                            RegulatoryEntry(
                                jurisdiction = "🇪🇺 European Union",
                                title = "Waste Framework Directive 2008/98/EC",
                                edition = "Updated by Directive 2018/851/EU",
                                keyPoints = listOf(
                                    "Waste hierarchy: prevention > reuse > recycling > recovery > disposal",
                                    "Healthcare waste classified as hazardous under Annex III",
                                    "Extended producer responsibility for pharmaceutical manufacturers",
                                    "Member states must achieve 70% healthcare waste recycling/recovery by 2035"
                                )
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = LightGray)
                            RegulatoryEntry(
                                jurisdiction = "🌐 International — Basel Convention",
                                title = "Basel Convention on Hazardous Wastes",
                                edition = "175 parties as of 2024",
                                keyPoints = listOf(
                                    "Controls transboundary movement of hazardous pharmaceutical waste",
                                    "Prior informed consent (PIC) required from receiving country",
                                    "2019 Plastic Waste Amendment extends to plastic healthcare waste",
                                    "Cytotoxic drugs listed in Annex I (Y31) as controlled substances"
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ════════════════════════════════════════════════════════════════
                // SECTION 5 — RESOURCES & LINKS
                // ════════════════════════════════════════════════════════════════
                SectionHeader(
                    title = "🔗  Resources & Official Guidelines",
                    subtitle = "Official WHO, NHS and regulatory documents",
                    expanded = resourcesExpanded,
                    onToggle = { resourcesExpanded = !resourcesExpanded }
                )

                AnimatedVisibility(visible = resourcesExpanded,
                    enter = expandVertically(), exit = shrinkVertically()) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        ResourceLink(
                            emoji = "🌍",
                            title = "WHO — Safe Management of Healthcare Waste",
                            subtitle = "Complete guide with country-specific recommendations",
                            url = "https://www.who.int/publications/i/item/9789241548564",
                            context = context
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ResourceLink(
                            emoji = "🇬🇧",
                            title = "NHS HTM 07-01",
                            subtitle = "Safe Management of Healthcare Waste — full technical memorandum",
                            url = "https://www.england.nhs.uk/publication/health-technical-memorandum-07-01-safe-management-of-healthcare-waste/",
                            context = context
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ResourceLink(
                            emoji = "🇮🇳",
                            title = "India BMW Rules 2016",
                            subtitle = "Ministry of Environment, Forest and Climate Change",
                            url = "https://cpcb.nic.in/Bio-Medical-Waste.php",
                            context = context
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ResourceLink(
                            emoji = "🎓",
                            title = "WHO Training Modules — Healthcare Waste",
                            subtitle = "Free training resources for healthcare waste management staff",
                            url = "https://www.who.int/tools/waste-training",
                            context = context
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ResourceLink(
                            emoji = "🌐",
                            title = "Basel Convention — Hazardous Waste",
                            subtitle = "International convention text and country guidance",
                            url = "https://www.basel.int",
                            context = context
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

// ── Helper composables ────────────────────────────────────────────────────────

@Composable
private fun HeroBadge(label: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.18f)
    ) {
        Text(
            label,
            fontSize = 11.sp,
            color = Color.White,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WhiteBackground,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle() }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = OnWhite)
                Text(subtitle, fontSize = 12.sp, color = MediumGray)
            }
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = TealPrimary
            )
        }
    }
}

@Composable
private fun CategoryDetailCard(cat: WasteCategory) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = WhiteBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Colour header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cat.colorHex)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(cat.bagLabel, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Surface(shape = RoundedCornerShape(8.dp), color = Color.White.copy(alpha = 0.25f)) {
                            Text(cat.whoCode, fontSize = 11.sp, color = Color.White,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(cat.categoryName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                DetailSection("📦  Examples of waste in this category", cat.examples)
                Spacer(modifier = Modifier.height(12.dp))
                DetailSection("⚙️  Approved treatment methods", cat.treatments)
                Spacer(modifier = Modifier.height(12.dp))

                LabelledBox(
                    label = "🗑️  Segregation Rule",
                    content = cat.segregationRule,
                    bgColor = cat.colorHex.copy(alpha = 0.08f),
                    textColor = OnWhite
                )
                Spacer(modifier = Modifier.height(8.dp))
                LabelledBox(
                    label = "⏱️  Max On-Site Storage",
                    content = cat.storageMax,
                    bgColor = Color(0xFFE3F2FD),
                    textColor = Color(0xFF1565C0)
                )
                Spacer(modifier = Modifier.height(8.dp))
                LabelledBox(
                    label = "⚖️  Regulatory Note",
                    content = cat.regulatoryNote,
                    bgColor = Color(0xFFF3E5F5),
                    textColor = Color(0xFF4A148C)
                )
            }
        }
    }
}

@Composable
private fun DetailSection(heading: String, items: List<String>) {
    Text(heading, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MediumGray)
    Spacer(modifier = Modifier.height(6.dp))
    items.forEach { item ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(TealPrimary)
                    .padding(top = 6.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(item, fontSize = 13.sp, color = OnWhite, lineHeight = 18.sp, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun LabelledBox(label: String, content: String, bgColor: Color, textColor: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = bgColor) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor)
            Spacer(modifier = Modifier.height(3.dp))
            Text(content, fontSize = 13.sp, color = textColor, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun TechCard(tech: TreatmentTech, expanded: Boolean, onToggle: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = WhiteBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tech.icon, fontSize = 24.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(tech.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = OnWhite)
                    Text(tech.suitableFor, fontSize = 11.sp, color = MediumGray, lineHeight = 15.sp)
                }
                Icon(
                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = TealPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded,
                enter = expandVertically(), exit = shrinkVertically()) {
                Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    HorizontalDivider(color = LightGray)
                    Spacer(modifier = Modifier.height(10.dp))
                    TechRow("🌡️  Temperature", tech.temperature)
                    TechRow("📈  Efficiency", tech.efficiency)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("How it works", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary)
                    Text(tech.howItWorks, fontSize = 13.sp, color = OnWhite, lineHeight = 18.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFFFF3E0)) {
                        Text(
                            "⚠️  Limitations: ${tech.limitations}",
                            fontSize = 12.sp,
                            color = Color(0xFFE65100),
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TechRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MediumGray, modifier = Modifier.width(130.dp))
        Text(value, fontSize = 12.sp, color = OnWhite, modifier = Modifier.weight(1f), lineHeight = 16.sp)
    }
}

@Composable
private fun SafetyCard(protocol: SafetyProtocol) {
    MediCard {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(TealPrimary),
                contentAlignment = Alignment.Center
            ) {
                Text(protocol.step, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(protocol.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = OnWhite)
                Spacer(modifier = Modifier.height(4.dp))
                Text(protocol.detail, fontSize = 13.sp, color = MediumGray, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun RegulatoryEntry(
    jurisdiction: String,
    title: String,
    edition: String,
    keyPoints: List<String>
) {
    Text(jurisdiction, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TealDark)
    Spacer(modifier = Modifier.height(2.dp))
    Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = OnWhite)
    Text(edition, fontSize = 12.sp, color = MediumGray)
    Spacer(modifier = Modifier.height(6.dp))
    keyPoints.forEach { point ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text("•", fontSize = 13.sp, color = TealPrimary, modifier = Modifier.width(14.dp))
            Text(point, fontSize = 13.sp, color = OnWhite, lineHeight = 17.sp, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ResourceLink(
    emoji: String,
    title: String,
    subtitle: String,
    url: String,
    context: android.content.Context
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = WhiteBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(emoji, fontSize = 24.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary)
                Text(subtitle, fontSize = 12.sp, color = MediumGray, lineHeight = 16.sp)
            }
            Text("↗", fontSize = 16.sp, color = TealPrimary)
        }
    }
}
