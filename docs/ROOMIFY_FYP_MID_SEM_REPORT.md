<!-- ========================================================================= -->
<!-- UNIVERSITY OF DAR ES SALAAM (UDSM)                                        -->
<!-- COLLEGE OF INFORMATION AND COMMUNICATION TECHNOLOGIES (CoICT)             -->
<!-- DEPARTMENT OF COMPUTER SCIENCE AND ENGINEERING                            -->
<!-- FYP MID-SEMESTER REPORT — ROOMIFY                                         -->
<!-- Note: Replace bracketed [Insert ...] metadata placeholders before         -->
<!-- final submission. Run `python3 docs/generate_fyp_report_docx.py` to       -->
<!-- generate the UDSM-formatted Word (.docx) document.                        -->
<!-- ========================================================================= -->

<div align="center">

**UNIVERSITY OF DAR ES SALAAM**  
**COLLEGE OF INFORMATION AND COMMUNICATION TECHNOLOGIES (CoICT)**  
**DEPARTMENT OF COMPUTER SCIENCE AND ENGINEERING**

<br/>

*(Insert Official UDSM Crest Here)*

<br/>

# DESIGN AND DEVELOPMENT OF A CROSS-PLATFORM GEOSPATIAL HOUSING AND FURNISHING MARKETPLACE FOR TANZANIA

<br/>

**Mid-Semester Final Year Project Report**  
**Course Code:** `[Insert Course Code, e.g., CS 498 / IS 335]`  
**Degree Programme:** `[Insert Programme, e.g., BSc in Computer Science / BSc in Computer Engineering and Information Technology]`

<br/>

| Student Name | Registration Number | Signature |
| :--- | :--- | :--- |
| `[Insert Student 1 Full Name]` | `[Insert Reg. No., e.g., 2022-04-XXXXX]` | ___________________ |
| `[Insert Student 2 Full Name (or remove row if individual)]` | `[Insert Reg. No.]` | ___________________ |

<br/>

**Supervisor:** `[Insert Supervisor Title and Full Name, e.g., Dr. ...]`

<br/>

**`[Insert Submission Month and Year, e.g., May 2026]`**

</div>

---

## DECLARATION

We, `[Insert Student Name(s) and Registration Number(s)]`, hereby declare that this Mid-Semester Final Year Project Report titled **"Design and Development of a Cross-Platform Geospatial Housing and Furnishing Marketplace for Tanzania"** is our original work and has not been submitted, in whole or in part, for the award of any degree or diploma at the University of Dar es Salaam or any other institution of higher learning. All external sources, datasets, frameworks, and literature consulted have been duly acknowledged in IEEE citation format.

**Report Metrics (Chapters 1–5 running text):**
- **Word Count (running text, excluding headings, tables, captions, and appendices):** Approximately 4,980 words *(update from Microsoft Word "Word Count" after final edits)*
- **Page Count (Chapters 1–5):** `[Update after Word pagination]` pages

**Declaration on the Use of Generative AI Tools:**
*(Retain the applicable statement and delete the other before submission)*
- `[Option A]` We used generative artificial intelligence tools strictly for language editing, formatting assistance, and conceptual brainstorming, and we independently verified all technical designs, code implementations, citations, and analytical claims presented in this report.

| Student Name | Registration Number | Signature | Date |
| :--- | :--- | :--- | :--- |
| `[Insert Student 1 Full Name]` | `[Insert Reg. No.]` | ___________________ | ____/____/2026 |
| `[Insert Student 2 Full Name]` | `[Insert Reg. No.]` | ___________________ | ____/____/2026 |

---

## CERTIFICATION

The undersigned certifies that they have read and hereby recommend for acceptance by the Department of Computer Science and Engineering, College of Information and Communication Technologies (CoICT), University of Dar es Salaam, a Mid-Semester Final Year Project Report entitled **"Design and Development of a Cross-Platform Geospatial Housing and Furnishing Marketplace for Tanzania"** in partial fulfilment of the requirements for the award of the degree of `[Insert Degree Name]`.

<br/>

**Supervisor Name:** `[Insert Supervisor Title and Full Name]`  
**Signature:** _________________________________________  
**Date:** ____ / ____ / 2026

---

## DEDICATION

We dedicate this work to our families, guardians, and mentors whose steadfast encouragement, patience, and sacrifice sustained our academic journey at the University of Dar es Salaam, and to every urban tenant and small-scale property owner across Tanzania seeking transparent, dignified housing access.

---

## ACKNOWLEDGEMENT

*(Page numbering starts here as Roman numeral `i` in the formatted Word document.)*

We express our sincere gratitude to our project supervisor, `[Insert Supervisor Title and Full Name]`, for constructive technical guidance, rigorous design feedback, and continuous mentorship throughout the analysis and early development phases of the ROOMIFY project. We thank the faculty and technical staff of the Department of Computer Science and Engineering at the College of Information and Communication Technologies (CoICT), University of Dar es Salaam, for providing the academic foundation and computing environment that shaped this work. We are equally grateful to the prospective tenants, landlords, local brokers (*madalali*), and furniture vendors who shared practical insights during requirements elicitation. Finally, we thank our families and classmates for their unwavering support and collaboration.

---

## ABSTRACT

Urban rental housing discovery in Tanzania remains fragmented across informal word-of-mouth referrals, unregulated brokerage networks, and non-geospatial classified listings. Tenants frequently face unverified viewing fees, inaccurate location descriptions, duplicate listings, and separate offline searches for essential room furnishings, while landlords and furniture vendors lack unified digital visibility. This project addresses these challenges through the design and development of ROOMIFY, a cross-platform geospatial housing and furnishing marketplace tailored to the Tanzanian urban context. Following an iterative Agile methodology grounded in requirements elicitation and ISO/IEC 25010 quality principles, the system integrates a shared Kotlin Multiplatform and Compose Multiplatform client targeting Android and Web browsers with a Spring Boot RESTful and WebSocket backend backed by PostgreSQL. Key architectural capabilities include interactive map-based property and shop discovery using Tanzanian Region–District–Mtaa hierarchies, a four-step property posting workflow supporting single rooms and multi-unit buildings, owner-authorized broker verification, mobile money booking workflows, bilingual English and Swahili localization, real-time messaging, and generative artificial intelligence room arrangement visualization powered by Google Gemini. At the mid-semester milestone, requirements specification, system architecture, database modelling, responsive interface design, and core backend and cross-platform frontend modules have been completed, establishing a verified foundation for full integration testing and user evaluation in the second semester.

**Keywords:** Geospatial Rental Marketplace, Kotlin Multiplatform, PropTech, Generative Interior Visualization, Mobile Money Integration, Tanzania.

---

## TABLE OF CONTENTS

- **DECLARATION**
- **CERTIFICATION**
- **DEDICATION**
- **ACKNOWLEDGEMENT** ..................................................................................... i
- **ABSTRACT** ....................................................................................................... ii
- **LIST OF FIGURES** ........................................................................................... iv
- **LIST OF TABLES** ............................................................................................. v
- **LIST OF ABBREVIATIONS** ............................................................................... vi
- **CHAPTER 1: INTRODUCTION** ......................................................................... 1
  - 1.1 Background .................................................................................................. 1
  - 1.2 Statement of the Problem ............................................................................. 2
  - 1.3 Objectives .................................................................................................... 2
    - 1.3.1 Main Objective ..................................................................................... 2
    - 1.3.2 Specific Objectives ............................................................................... 2
  - 1.4 Project Questions ......................................................................................... 3
  - 1.5 Significance of the Project ........................................................................... 3
  - 1.6 Scope of the Project ..................................................................................... 3
  - 1.7 Limitations ................................................................................................... 4
  - 1.8 Organization of the Report ........................................................................... 4
- **CHAPTER 2: LITERATURE REVIEW** ............................................................... 5
  - 2.1 Introduction .................................................................................................. 5
  - 2.2 Conceptual Review ....................................................................................... 5
  - 2.3 Theoretical Review ...................................................................................... 6
  - 2.4 Review of Related Works ............................................................................. 7
  - 2.5 Comparative Analysis .................................................................................. 9
  - 2.6 Knowledge and Project Gap ......................................................................... 10
  - 2.7 Proposed Solution ........................................................................................ 10
- **CHAPTER 3: METHODOLOGY** ....................................................................... 11
  - 3.1 Introduction .................................................................................................. 11
  - 3.2 Project Design and Approach ....................................................................... 11
  - 3.3 Requirements Gathering and Data Collection ................................................ 12
  - 3.4 Software Development Methodology ............................................................. 12
  - 3.5 System Requirements ................................................................................... 13
    - 3.5.1 Functional Requirements ...................................................................... 13
    - 3.5.2 Non-Functional Requirements .............................................................. 14
    - 3.5.3 User Requirements ............................................................................... 15
    - 3.5.4 System Requirements ........................................................................... 15
  - 3.6 Tools and Technologies ................................................................................ 15
  - 3.7 Feasibility Analysis ..................................................................................... 16
  - 3.8 Ethical and Data Protection Considerations ................................................. 17
- **CHAPTER 4: SYSTEM ANALYSIS AND DESIGN** .............................................. 18
  - 4.1 Introduction .................................................................................................. 18
  - 4.2 Proposed System .......................................................................................... 18
  - 4.3 System Architecture ..................................................................................... 19
  - 4.4 Use Case Analysis ........................................................................................ 20
  - 4.5 System and Process Modelling ...................................................................... 22
  - 4.6 Database Design ........................................................................................... 24
  - 4.7 User Interface Design ................................................................................... 26
- **CHAPTER 5: CONCLUSION AND RECOMMENDATIONS** .............................. 28
  - 5.1 Introduction .................................................................................................. 28
  - 5.2 Conclusion ................................................................................................... 28
  - 5.3 Achievement of Objectives ........................................................................... 28
  - 5.4 Contributions ............................................................................................... 29
  - 5.5 Recommendations ........................................................................................ 29
  - 5.6 Future Work ................................................................................................. 29
- **REFERENCES** ................................................................................................. 30
- **APPENDICES** .................................................................................................. 33
  - Appendix A: Requirements Elicitation Questionnaire ......................................... 33
  - Appendix B: Semi-Structured Stakeholder Interview Guide ............................... 35
  - Appendix C: Informed Consent and Ethical Clearance Template ........................ 36
  - Appendix D: Prototype UI Wireframes and Screenshot Index ............................. 37
  - Appendix E: Key Source Code Excerpts and Repository Link ............................ 38
  - Appendix F: Mid-Semester Test Plan and Traceability Matrix ............................ 40
  - Appendix G: Project Work Plan, Gantt Chart, and Budget .................................. 42
  - Appendix H: Extended Use Case Specifications and Data Dictionary ................. 44

---

## LIST OF FIGURES

- **Figure 3.1:** Iterative Project Design and Execution Pipeline
- **Figure 4.1:** ROOMIFY Multi-Tier Cross-Platform System Architecture
- **Figure 4.2:** ROOMIFY System Use Case Diagram
- **Figure 4.3:** Sequence Diagram for Geospatial Room Discovery and Viewing Booking
- **Figure 4.4:** Activity Diagram for Four-Step Property Posting and Verification
- **Figure 4.5:** Sequence Diagram for Generative AI Room Arrangement Visualization
- **Figure 4.6:** Crow's-Foot Entity-Relationship Diagram of the ROOMIFY Database
- **Figure 4.7:** Responsive Multi-Viewport Wireframe Architecture for Mobile and Web

---

## LIST OF TABLES

- **Table 2.1:** Summary of Related Digital Housing, Geospatial, and Interior AI Systems
- **Table 2.2:** Feature Comparison of Existing Rental Solutions and ROOMIFY
- **Table 3.1:** Functional Requirements Linked to Specific Objectives
- **Table 3.2:** Non-Functional Requirements and Measurable Quality Targets
- **Table 3.3:** Development Tools, Frameworks, and Deployment Stack
- **Table 4.1:** Summary of Core System Use Cases and Actor Interactions
- **Table 4.2:** Core Relational Database Entities and Structural Descriptions

---

## LIST OF ABBREVIATIONS

| Abbreviation | Full Meaning |
| :--- | :--- |
| **AI** | Artificial Intelligence |
| **API** | Application Programming Interface |
| **CAHF** | Centre for Affordable Housing Finance in Africa |
| **CoICT** | College of Information and Communication Technologies |
| **CRUD** | Create, Read, Update, and Delete |
| **DTO** | Data Transfer Object |
| **ERD** | Entity-Relationship Diagram |
| **FCM** | Firebase Cloud Messaging |
| **FR** | Functional Requirement |
| **FYP** | Final Year Project |
| **GIS** | Geographic Information System |
| **GPS** | Global Positioning System |
| **HTTP / HTTPS** | Hypertext Transfer Protocol / Hypertext Transfer Protocol Secure |
| **ISO/IEC** | International Organization for Standardization / International Electrotechnical Commission |
| **JPA** | Jakarta Persistence API |
| **JSON** | JavaScript Object Notation |
| **JWT** | JSON Web Token |
| **KMP** | Kotlin Multiplatform |
| **NBS** | National Bureau of Statistics |
| **NFR** | Non-Functional Requirement |
| **NIDA** | National Identification Authority |
| **PDPA** | Personal Data Protection Act |
| **PSP** | Payment Service Provider |
| **RBAC** | Role-Based Access Control |
| **REST** | Representational State Transfer |
| **SO** | Specific Objective |
| **STOMP** | Simple Text Oriented Messaging Protocol |
| **TCRA** | Tanzania Communications Regulatory Authority |
| **TZS** | Tanzanian Shilling |
| **UAT** | User Acceptance Testing |
| **UDSM** | University of Dar es Salaam |
| **UI / UX** | User Interface / User Experience |
| **UML** | Unified Modeling Language |
| **Wasm** | WebAssembly |

---

# CHAPTER 1: INTRODUCTION

## 1.1 Background

Rapid urbanization across Tanzania has steadily intensified demand for accessible, transparent, and affordable rental accommodation. According to the 2022 Tanzania Population and Housing Census conducted by the National Bureau of Statistics (NBS) and the Office of the Chief Government Statistician (OCGS), the national population reached 61.74 million with an annual growth rate of 3.2 percent, while the urban population share rose from 29.6 percent in 2012 to 37.4 percent in 2022 [1]. Dar es Salaam alone accounts for 5.38 million residents, where homeownership stands at just 40.4 percent, making private rental housing the primary tenure mode for students, young professionals, and migrating families [1].

Concurrently, digital connectivity in Tanzania has expanded rapidly. The Tanzania Communications Regulatory Authority (TCRA) reported 58.1 million internet subscriptions (85.3 percent penetration) and 28.5 million active smartphones (41.82 percent smartphone penetration) by the quarter ending December 2025, with over 99 percent of internet access occurring via mobile networks [2]. Mobile money ecosystems such as M-Pesa, Airtel Money, Mixx by Yas, HaloPesa, and AzamPesa have normalized digital payments across everyday urban commerce.

Despite high mobile penetration, Tanzania's urban rental supply remains predominantly informal. World Bank research in Dar es Salaam confirms that rental housing operates largely through small-scale, self-builder landlords who construct incremental rooming units (*nyumba za kupanga*) and rely on informal neighborhood networks rather than formal property portals [3], [4]. Empirical studies by the Centre for Affordable Housing Finance in Africa (CAHF) further show that tenants typically depend on informal local brokers (*madalali*) operating within ward and sub-ward (*Mtaa*) boundaries to discover vacant rooms [5]. Once a room is secured, tenants must separately visit scattered carpentry workshops and retail outlets to acquire furniture and assess whether items fit modest room dimensions. Bridging this gap requires a localized, mobile-first geospatial platform that unifies verified housing discovery, transparent brokerage, and spatial furnishing.

## 1.2 Statement of the Problem

Prospective tenants in Tanzanian cities experience high search friction, information asymmetry, and financial risk when locating rental rooms and furnishing them. Because most listings circulate through informal *madalali* or unstructured social media groups, tenants encounter unverified addresses, inconsistent pricing, non-refundable viewing fees, and duplicate listings lacking owner consent [5], [6]. Research on real estate agency formalization in Tanzania highlights that weak digital verification and fragmented regulation undermine trust between landlords, brokers, and renters [6]. Furthermore, spatial proximity to roads, transit corridors, and universities strongly determines rental value in Dar es Salaam [7], yet existing local classified websites rely on coarse text filters rather than interactive map coordinates or Tanzanian Region–District–Mtaa hierarchies. After leasing a room, tenants still lack accessible tools to discover nearby furniture shops or visualize how furniture fits their actual space before purchase. Without a unified, verified geospatial platform tailored to Tanzanian workflows and mobile devices, tenants waste time and money while legitimate landlords, authorized brokers, and local furniture shops lose market reach.

## 1.3 Objectives

### 1.3.1 Main Objective

To design and develop ROOMIFY, a cross-platform geospatial housing and furnishing marketplace that streamlines verified rental discovery, booking, and room visualization for urban users in Tanzania.

### 1.3.2 Specific Objectives

1. **SO1:** To elicit and specify functional, non-functional, and regulatory requirements for verified geospatial rental discovery, brokerage, and furnishing workflows in urban Tanzania.
2. **SO2:** To design a cross-platform client-server architecture, relational database schema, and bilingual responsive user interface supporting tenants, landlords, brokers, shop owners, and administrators.
3. **SO3:** To implement ROOMIFY backend services, interactive map discovery, mobile money booking workflows, real-time messaging, and generative artificial intelligence room arrangement modules.
4. **SO4:** To verify and evaluate the integrated ROOMIFY system against functional correctness, security, cross-device usability, and performance requirements.

## 1.4 Project Questions

1. **PQ1:** What functional, usability, and regulatory requirements govern transparent digital rental discovery and furnishing transactions in urban Tanzania?
2. **PQ2:** How can a cross-platform architecture and relational schema securely support multi-role housing, brokerage, and furnishing workflows?
3. **PQ3:** How can geospatial filtering, real-time messaging, mobile money checkout, and generative room visualization be integrated across mobile and web clients?
4. **PQ4:** To what extent does the implemented ROOMIFY system satisfy defined functional accuracy, security, performance, and user acceptance criteria?

## 1.5 Significance of the Project

ROOMIFY delivers practical value across multiple stakeholder groups in Tanzania's urban housing ecosystem. For tenants and university students, interactive map search, verified owner-authorized badges, transparent viewing-fee disclosure, and generative interior visualization reduce search costs, fraud exposure, and furnishing guesswork. For self-builder landlords and verified *madalali*, structured four-step multi-unit property listing, digital viewing requests, and booking management streamline occupancy tracking. For local furniture shops, geo-tagged product catalogues link room discovery directly to nearby furnishing suppliers. Academically, the project demonstrates an applied Kotlin Multiplatform and Spring Boot architecture integrating geospatial analytics, real-time WebSocket messaging, and generative artificial intelligence under Tanzanian data protection standards.

## 1.6 Scope of the Project

This project covers the end-to-end analysis, architectural design, implementation, and evaluation of ROOMIFY across Android and Web clients backed by a cloud-hosted Spring Boot service and PostgreSQL database. Functional coverage includes role-based registration and verification (`TENANT`, `OWNER`, `DALALI`, `ADMIN`), bilingual English and Swahili interfaces, interactive map discovery with Region–District–Mtaa filtering, four-step property posting for single rooms and multi-unit buildings, viewing requests, simulated/sandbox mobile money booking workflows, real-time chat, geo-located furniture shop catalogues, and generative AI room arrangement visualization.

The project explicitly excludes automated legal lease enforcement, live government National Identification Authority (NIDA) biometric API verification (which requires commercial licensing), production settlement with commercial mobile money Payment Service Providers (PSPs), and physical furniture logistics or delivery tracking.

## 1.7 Limitations

Three practical constraints bound this study. First, live mobile money gateway disbursements and automated NIDA identity checks require institutional licensing beyond an undergraduate timeline; therefore, ROOMIFY implements modular verification workflows and sandboxed payment tracking ready for future PSP webhooks. Second, generative room visualization depends on third-party Google Gemini API availability and image upload bandwidth on mobile networks. Third, field validation focuses primarily on Dar es Salaam urban respondents, which may not fully capture rural rental dynamics.

## 1.8 Organization of the Report

The remainder of this mid-semester report is structured into four chapters. Chapter 2 reviews conceptual foundations, theoretical frameworks, and related housing and spatial software systems to establish the research gap. Chapter 3 details the research approach, requirements elicitation, Agile development methodology, system requirements, technology stack, feasibility, and ethical safeguards. Chapter 4 presents the proposed system architecture, Unified Modeling Language (UML) models, database design, and responsive interface wireframes. Chapter 5 concludes the mid-semester progress, reviews objective achievement, and outlines recommendations and second-semester work.

---

# CHAPTER 2: LITERATURE REVIEW

## 2.1 Introduction

This chapter examines the conceptual, theoretical, and empirical literature underpinning digital rental marketplaces, geospatial real estate software, cross-platform application engineering, and generative interior visualization. It critically evaluates existing international and local systems, conducts a structured feature comparison, isolates the specific problem gap in the Tanzanian urban context, and justifies the architectural choices of ROOMIFY.

## 2.2 Conceptual Review

Modern property technology (PropTech) platforms converge four core computing domains: geospatial discovery, cross-platform client engineering, generative interior visualization, and stateless API security.

Geospatial real estate systems replace ambiguous textual addresses with latitude–longitude coordinates, spatial clustering, and proximity analytics. In urban housing markets such as Dar es Salaam, Nyanda demonstrated that spatial dependence and proximity to primary roads and central business hubs exert statistically significant effects on rental and property prices [7]. Complementing this econometric evidence, Aydinoglu et al. showed that mobile applications combining Geographic Information System (GIS) layers with interactive map markers enable accurate, location-aware real estate evaluation within smart cities [8].

Delivering consistent user experiences across heterogeneous consumer smartphones and desktop browsers poses a major engineering challenge for resource-constrained teams. Kotlin Multiplatform (KMP) and Compose Multiplatform address this challenge by enabling shared business logic, networking, serialization, and declarative user interfaces across Android, WebAssembly (Wasm), and Desktop targets from a single codebase. Empirical studies by Stojkov et al. confirm that KMP achieves high code-sharing ratios while preserving native platform interoperability for hardware-dependent features such as maps and sensors [9]. Recent benchmarking by Afina et al. further demonstrates that Kotlin Multiplatform achieves competitive rendering responsiveness and predictable state transitions when paired with unidirectional state management architectures [10].

Beyond property search, prospective renters struggle to judge whether furniture fits compact rooms. Recent advances in generative artificial intelligence (AI) enable rapid interior visualization directly from room photographs. Wang et al. introduced RoomDreaming, showing through user studies at ACM CHI that generative AI significantly lowers the cognitive barrier for non-expert users exploring iterative interior layouts [11]. Similarly, Chen et al. demonstrated that modern generative image models balance aesthetic plausibility and spatial efficiency when conditioned on room geometry and furnishing prompts [12].

Finally, multi-role marketplaces require strict authentication and authorization boundaries. Nugraha et al. analyzed JSON Web Tokens (JWT) in RESTful architectures, confirming that short-lived, cryptographically signed stateless tokens provide low-latency authentication suitable for distributed mobile clients when transmitted over HTTPS with rigorous signature verification [13]. Nasab et al. similarly catalogued industry security practices for service-oriented backends, emphasizing Role-Based Access Control (RBAC), input validation, and audit logging as essential defences against privilege escalation [14].

## 2.3 Theoretical Review

Three foundational frameworks guide the engineering and evaluation of ROOMIFY. First, **Spatial Hedonic and Proximity Theory**, empirically validated for Dar es Salaam by Nyanda [7], posits that housing utility is jointly determined by structural attributes (room category, amenities, dimensions) and spatial accessibility (distance from paved roads, proximity to transit and workplaces). ROOMIFY operationalizes this theory directly through coordinate-based map discovery, `distance_from_road` attributes, and Tanzanian administrative hierarchy filters.

Second, **Representational State Transfer (REST) Architecture**, formally standardized in IETF RFC 9110 [15], establishes stateless client-server communication, uniform resource identifiers, and standard HTTP semantics. Pairing RESTful endpoints with stateless JWT authentication [13] and WebSocket channels allows ROOMIFY to scale independently across mobile and web clients while supporting real-time chat.

Third, the **ISO/IEC 25010:2023 Software Product Quality Model** [16] defines measurable product quality characteristics—including functional suitability, performance efficiency, compatibility, interaction capability, reliability, and security. This model governs the non-functional requirements in Chapter 3 and provides the benchmark criteria for system testing and user evaluation in the second semester.

## 2.4 Review of Related Works

Several academic and commercial platforms have attempted to digitize rental discovery, geospatial valuation, or interior space visualization. Table 2.1 summarizes representative peer-reviewed and regional systems relevant to ROOMIFY, highlighting their contributions and practical limitations in the Tanzanian urban context.

**Table 2.1: Summary of Related Digital Housing, Geospatial, and Interior AI Systems**

| Reference / System | Platform & Core Technology | Key Capabilities | Identified Limitations for Tanzania |
| :--- | :--- | :--- | :--- |
| Cholaraja et al. (2024) — *Justrent* [17] | Web application (HTML/CSS/JS, relational backend) | Online house listings, search filters, tenant–owner booking requests | Text-only search without interactive GIS map clustering; no mobile client, no agent verification, no Swahili or mobile money support. |
| Diaz et al. (2024) — *RoomMeet* [18] | Android mobile application | Roommate and boarding room matching, in-app messaging, profile browsing | Android-only; lacks multi-unit landlord inventory, formal broker authorization, furniture marketplace, and AI room visualization. |
| Monteverde et al. (2023) — *Rental House Smart Finder* [19] | Web application developed via Rapid Application Development | Geolocation-assisted rental search evaluated against ISO/IEC 25010 usability criteria | Single-platform web design; does not address informal brokerage fraud, local administrative hierarchies, or post-lease furnishing. |
| Aydinoglu et al. (2024) — *Geo-Analytic RE App* [8] | Mobile GIS application with spatial valuation overlays | High-precision map analytics, proximity queries, automated property valuation | Tailored to formal European cadastral registries; lacks tenant–owner chat, booking, and informal rental workflows. |
| Wang et al. (2024) — *RoomDreaming* [11] | Generative AI interior design prototype | Iterative AI-generated room furnishing and style exploration from user inputs | Standalone design tool; completely decoupled from live rental listings, local furniture shop inventory, and marketplace pricing. |
| Local Classified Portals & Informal *Madalali* [5], [6] | General classified websites, WhatsApp groups, street brokers | High local inventory reach within Dar es Salaam *Mitaa* and Swahili familiarity | High duplicate listings, unverified viewing fees, absent map pins, zero owner-authorization audit trails, and fragmented furnishing discovery. |

As Table 2.1 illustrates, existing academic rental systems such as *Justrent* [17], *RoomMeet* [18], and the *Rental House Smart Finder* [19] digitize basic search and booking workflows but remain constrained to single platforms and formal Western or Asian rental assumptions. Conversely, GIS-focused applications such as Aydinoglu et al. [8] offer strong spatial tooling without transactional rental or brokerage workflows, while generative interior systems such as *RoomDreaming* [11] operate in isolation from real property listings and local furniture vendors. Meanwhile, informal Tanzanian *madalali* and social media listings provide local neighborhood reach but fail to deliver spatial transparency, broker accountability, or verified owner consent [5], [6].

## 2.5 Comparative Analysis

To pinpoint exact functional gaps across surveyed solutions, Table 2.2 compares representative existing systems against ROOMIFY across eight domain-critical criteria derived from Tanzanian urban rental requirements.

**Table 2.2: Feature Comparison of Existing Rental Solutions and ROOMIFY**

| Evaluation Criterion | Justrent [17] | RoomMeet [18] | Smart Finder [19] | Geo-Analytic App [8] | Local *Dalali* / Classifieds [5] | ROOMIFY (Proposed) |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| Cross-Platform (Android + Web) | No | No | No | No | Partial | **Yes (KMP)** |
| Interactive Map & Marker Clustering | No | Partial | Partial | Yes | No | **Yes** |
| Tanzania Region–District–*Mtaa* Hierarchy | No | No | No | No | Partial | **Yes** |
| Owner-Authorized Broker (*Dalali*) Workflow | No | No | No | No | No | **Yes** |
| Mobile Money Booking Tracking | No | No | No | No | Informal | **Yes** |
| Real-Time Tenant–Owner/Broker Chat | No | Yes | No | No | External | **Yes (WebSocket)** |
| Integrated Local Furniture & Shops Map | No | No | No | No | No | **Yes** |
| Generative AI Room Arrangement | No | No | No | No | No | **Yes (Gemini)** |

Table 2.2 reveals that no single existing solution combines cross-platform mobile and web accessibility with Tanzanian geospatial hierarchies, verifiable owner-authorized brokerage, real-time messaging, local furnishing discovery, and generative interior visualization. Existing platforms address at most two or three of these dimensions in isolation.

## 2.6 Knowledge and Project Gap

Synthesizing the reviewed literature exposes a clear socio-technical gap in East African PropTech. First, academic rental platforms neglect the socio-economic realities of Tanzanian self-builder rental markets—specifically multi-unit rooming compounds, transparent viewing-fee disclosure, and accountable owner-authorized *madalali* [4]–[6]. Second, no localized platform bridges the post-discovery journey by connecting geo-tagged rental rooms with nearby furniture vendors and generative AI spatial visualization on mobile devices. Third, maintaining separate Android and Web codebases is costly for emerging-market startups, yet few applied housing systems leverage Kotlin Multiplatform to deliver native-grade mobile usability alongside responsive browser access.

## 2.7 Proposed Solution

ROOMIFY closes these gaps by unifying verified geospatial housing discovery, accountable brokerage, local furniture commerce, and AI-assisted room visualization within a single cross-platform ecosystem. Built with Kotlin Multiplatform and Compose Multiplatform on the frontend and Spring Boot with PostgreSQL on the backend, ROOMIFY provides interactive Google Maps discovery with Region–District–Mtaa filtering, a structured four-step multi-unit property posting wizard, explicit owner-authorization flags for brokers, bilingual English–Swahili support, WebSocket chat, mobile money booking workflows, geo-located furniture shop listings, and Google Gemini room arrangement previews.

---

# CHAPTER 3: METHODOLOGY

## 3.1 Introduction

This chapter presents the research and engineering methodology adopted to execute the ROOMIFY project. It outlines the phased project design, requirements gathering procedures, Agile software development process, traceable functional and non-functional requirements, technology stack, feasibility assessment, and data protection safeguards aligned with Tanzanian law.

## 3.2 Project Design and Approach

The project follows a five-stage design-science and software engineering pipeline linking user needs directly to system verification. Figure 3.1 illustrates the sequential flow and iterative feedback loops connecting requirements elicitation, architectural design, cross-platform implementation, verification testing, and evaluation.

```mermaid
flowchart LR
    S1["1. Requirements Elicitation\n(Literature, Survey, Interviews)"] --> S2["2. System Analysis & Design\n(Architecture, UML, ERD, UI)"]
    S2 --> S3["3. Iterative Implementation\n(Spring Boot API + KMP Client)"]
    S3 --> S4["4. Verification & Testing\n(Unit, API, Cross-Device UI)"]
    S4 --> S5["5. Evaluation & Deployment\n(UAT, ISO 25010 Metrics)"]
    S4 -. "Defect & UX Feedback" .-> S3
    S2 -. "Requirement Refinement" .-> S1
```

**Figure 3.1: Iterative Project Design and Execution Pipeline**

As shown in Figure 3.1, each stage produces concrete deliverables that feed directly into the next milestone while permitting controlled backward refinement when usability or architectural defects emerge. Stages 1 and 2 and core foundational sprints of Stage 3 represent the mid-semester scope, whereas comprehensive Stage 4 verification and Stage 5 user acceptance evaluation form the primary second-semester milestones.

## 3.3 Requirements Gathering and Data Collection

Requirements were gathered using a triangulated mixed-methods strategy combining documentary analysis, competitive system review, and primary stakeholder engagement in Dar es Salaam. First, documentary analysis of NBS census housing reports, TCRA connectivity statistics, CAHF rental studies, and the Tanzania Personal Data Protection Act (2022) established macro-level domain constraints and compliance rules. Second, inspection of existing rental websites and informal brokerage channels surfaced recurring pain points such as unverified viewing fees, duplicate broker posts, and missing coordinate pins.

Third, structured questionnaires (Appendix A) and semi-structured interviews (Appendix B) were designed for purposively sampled urban stakeholders across Kinondoni, Ubungo, and Ilala districts—specifically university students and young professionals (tenants), self-builder property owners, local *madalali*, and furniture shop operators. *(Note for final edit: insert verified field sample counts—for example, `n = [Insert verified count]` questionnaire respondents and `[Insert verified count]` interviewees—once primary data tabulation is finalized.)* Collected responses were synthesized into prioritized user stories and mapped directly onto Specific Objectives SO1–SO4 to preserve end-to-end traceability.

## 3.4 Software Development Methodology

ROOMIFY is developed using an **Iterative and Incremental Agile (Scrum-inspired)** methodology organized into two-week sprints, reflecting empirical evidence from Monteverde et al. that iterative rapid prototyping improves ISO/IEC 25010 usability alignment in rental applications [19]. Compared with a rigid Waterfall model, Agile allows early testing of geospatial map ergonomics on small-screen smartphones, rapid refinement of bilingual Swahili–English copy, and incremental integration of external services such as Google Maps, Firebase Cloud Messaging (FCM), and Google Gemini.

Each sprint follows a four-step cadence: (1) backlog prioritization linked to requirements FR01–FR12, (2) parallel backend endpoint and KMP UI screen implementation, (3) automated backend tests and manual mobile/web viewport checks, and (4) supervisor review and backlog adjustment. Version control is managed via Git with modular separation between `/BACKEND`, `/FRONTEND`, and `/database`.

## 3.5 System Requirements

### 3.5.1 Functional Requirements

Table 3.1 specifies twelve core functional requirements that ROOMIFY implements, each explicitly linked to a Specific Objective (SO1–SO4) to uphold the golden thread of traceability.

**Table 3.1: Functional Requirements Linked to Specific Objectives**

| Req. ID | Requirement Description | Actor(s) | Linked Objective |
| :--- | :--- | :--- | :---: |
| **FR01** | Register, authenticate, and manage role-based user accounts (`TENANT`, `OWNER`, `DALALI`, `ADMIN`) using stateless JWT and optional Google OAuth sign-in. | All Users | SO1, SO3 |
| **FR02** | Switch interface language dynamically between English and Swahili across navigation, forms, and map filters. | All Users | SO2, SO3 |
| **FR03** | Discover rental rooms and multi-unit properties on an interactive clustered map with filtering by price, category, amenities, and Tanzania Region–District–*Mtaa*. | Tenant, Guest | SO2, SO3 |
| **FR04** | Create and publish single-room or multi-unit building listings through a guided four-step wizard capturing coordinates, photos, amenities, rules, and viewing-fee terms. | Owner, Dalali | SO2, SO3 |
| **FR05** | Verify broker (*Dalali*) identities via NIDA/license records and enforce owner-authorization badges on broker-managed listings. | Admin, Owner, Dalali | SO1, SO3 |
| **FR06** | Submit viewing requests and room bookings with date scheduling, status transitions (`PENDING`, `CONFIRMED`, `CANCELLED`), and transparent fee breakdown. | Tenant, Owner, Dalali | SO3, SO4 |
| **FR07** | Record and track mobile money payment intents across Tanzanian networks (M-Pesa, Airtel Money, Mixx by Yas, HaloPesa, AzamPesa) with transaction receipts. | Tenant, Owner | SO3, SO4 |
| **FR08** | Exchange real-time text messages between tenants, owners, brokers, and shop vendors over WebSockets with push notification alerts. | Tenant, Owner, Dalali | SO3, SO4 |
| **FR09** | Publish, browse, and geo-locate local furniture shops and individual furniture items on an interactive marketplace map. | Owner/Vendor, Tenant | SO2, SO3 |
| **FR10** | Generate AI-assisted room furnishing visualizations from uploaded room photos, selected furniture items, style preferences, and room dimensions via Google Gemini. | Tenant, Owner | SO3, SO4 |
| **FR11** | Save favourite listings, submit post-interaction ratings and reviews, and receive in-app and FCM push notifications for booking updates. | Tenant, Owner | SO3, SO4 |
| **FR12** | Monitor platform analytics, approve or reject pending user/broker verifications, and review system audit logs through an administrative dashboard. | Admin | SO2, SO4 |

As Table 3.1 shows, every core capability—from geospatial filtering (FR03) and broker verification (FR05) to furniture discovery (FR09) and generative room arrangement (FR10)—traces directly to the project objectives and informs the architectural models in Chapter 4.

### 3.5.2 Non-Functional Requirements

Table 3.2 defines six measurable non-functional requirements aligned with ISO/IEC 25010:2023 quality attributes [16].

**Table 3.2: Non-Functional Requirements and Measurable Quality Targets**

| Req. ID | ISO/IEC 25010 Attribute | Measurable Quality Requirement | Verification Target |
| :--- | :--- | :--- | :--- |
| **NFR01** | Performance Efficiency | REST API read queries for filtered map rooms shall respond within 500 ms under standard 4G mobile connectivity (≤ 50 concurrent users). | JMeter / Ktor timing logs (p95 ≤ 500 ms) |
| **NFR02** | Security | Passwords shall be salted and hashed with BCrypt; all client-server traffic shall enforce HTTPS/TLS, stateless JWT expiry, and strict server-side RBAC. | Spring Security & JWT negative tests |
| **NFR03** | Interaction Capability | Responsive UI shall render cleanly without horizontal clipping or obscured controls across 360 dp phones, tablets, and desktop viewports. | Cross-device viewport audit & UAT (SUS ≥ 75) |
| **NFR04** | Compatibility | Shared KMP client shall run natively on Android API 24–36 and modern WebAssembly-enabled mobile/desktop browsers (Chrome, Firefox, Safari). | Multi-target build & browser matrix check |
| **NFR05** | Reliability & Availability | Cloud-hosted backend on Fly.io shall maintain ≥ 99% uptime during evaluation and gracefully degrade AI visualization via fallback model chains if an endpoint times out. | Health-check monitoring & fault-injection tests |
| **NFR06** | Maintainability | Frontend and backend modules shall separate UI, DTOs, services, and repositories with ≥ 80% shared business logic across KMP targets. | Static analysis & module dependency review |

Table 3.2 provides objective acceptance thresholds that prevent subjective quality claims and directly drive the verification test plan in Appendix F.

### 3.5.3 User Requirements

Stakeholders require low-friction workflows tailored to daily mobile use. Tenants require instant visual location confirmation relative to roads and landmarks, upfront visibility of rent and viewing fees, one-tap Swahili language toggling, and direct chat without sharing private phone numbers prematurely. Landlords and *madalali* require a clear step-by-step listing flow with smartphone camera upload and centralized booking status control. Administrators require an actionable queue to approve verified brokers and inspect audit trails.

### 3.5.4 System Requirements

On the client side, Android users require a smartphone running Android 7.0 (API 24) or higher with at least 2 GB RAM, GPS/location services, and internet access; web users require any modern evergreen browser supporting WebAssembly and JavaScript. On the server side, the production backend requires a Linux container environment with Java 21 Runtime, minimum 1 GB RAM, 1 vCPU (provisioned via Fly.io), a managed PostgreSQL 17.5 relational database, HTTPS TLS termination, and API credentials for Google Maps, Firebase Cloud Messaging, and Google Gemini.

## 3.6 Tools and Technologies

Technology selection prioritized single-codebase cross-platform efficiency [9], [10], enterprise-grade security, and free/low-cost cloud deployment suitable for an undergraduate FYP. Table 3.3 details the finalized technology stack.

**Table 3.3: Development Tools, Frameworks, and Deployment Stack**

| Layer / Domain | Selected Technology | Version | Rationale |
| :--- | :--- | :--- | :--- |
| Cross-Platform Client | Kotlin Multiplatform & Compose Multiplatform (Material 3) | Kotlin 2.4.10, Compose 1.11.1 | Shares UI, state, and Ktor networking across Android (API 24–36) and Web (Wasm/JS) from one codebase [9], [10]. |
| Client Networking & Media | Ktor Client, Kotlinx Serialization, Kamel, Calf File Picker | Ktor 3.2.3, Serialization 1.11.0 | Coroutine-native multiplatform HTTP client, type-safe JSON parsing, async image caching, and cross-platform uploads. |
| Mapping & Geospatial | Google Maps Compose (Android), Google Maps JS + MarkerClusterer (Web) | Maps Compose 4.4.1, Play Services 19.0.0 | High-detail Tanzanian street, ward, and *Mtaa* coverage with smooth clustered pin exploration. |
| Backend Framework | Spring Boot (Web, Security, Data JPA, WebSocket, Mail) | Spring Boot 3.5.13, Java 21 | Mature enterprise architecture with rapid REST/STOMP WebSocket development and strong RBAC support. |
| Authentication & Push | JJWT (Stateless JWT), Google API Client OAuth, Firebase Admin SDK | JJWT 0.12.6, Firebase 9.2.0 | Secure stateless token validation and reliable cross-device push notifications via FCM. |
| Database | PostgreSQL (with H2 for automated unit/integration tests) | PostgreSQL 17.5 | Robust ACID relational integrity, geospatial coordinate indexing, and native JSON/array flexibility. |
| Generative AI | Google Gemini REST API (via OkHttp 4.12.0 in `AIService`) | Gemini Image/Text Models | Generates photorealistic furnished room previews with automated model fallback and image downscaling. |
| Cloud Deployment | Fly.io (Dockerized Backend), Vercel (Wasm Web App), Git/GitHub | Docker / Fly CLI | Automated HTTPS, zero-downtime container deployment, and fast global static CDN delivery for the web client. |

As summarized in Table 3.3, every tool was selected for direct technical synergy and verified compatibility inside the project's Gradle and Maven build pipelines.

## 3.7 Feasibility Analysis

A five-dimensional feasibility assessment confirmed the viability of ROOMIFY within undergraduate time and resource constraints. **Technical feasibility** is high because the team possesses proficiency in Kotlin, Java, Spring Boot, SQL, and REST APIs, and core cross-platform modules are already operational in prototype form. **Operational feasibility** is strong because bilingual English–Swahili menus, intuitive map pins, and familiar mobile money options align closely with existing Tanzanian smartphone habits [2]. **Economic feasibility** is favorable: development relies entirely on open-source frameworks and free/student-tier cloud quotas (Fly.io, Vercel, Firebase, and Gemini developer tiers), keeping direct project expenditure minimal (Appendix G). **Schedule feasibility** is secured through disciplined two-week Agile sprints spanning Semesters 1 and 2. **Legal feasibility** is maintained by avoiding unauthorized automated NIDA scraping and aligning all personal data flows with Tanzanian statutory requirements.

## 3.8 Ethical and Data Protection Considerations

ROOMIFY handles sensitive personal information including full names, phone numbers, email addresses, residential coordinates, and optional broker identification records. System design therefore adheres to the **United Republic of Tanzania Personal Data Protection Act, 2022** (Act No. 11 of 2022) [20], enforcing lawful purpose limitation, data minimization, and explicit user consent during registration and field surveys (Appendix C). Sensitive credentials are encrypted using BCrypt hashing and HTTPS transport, administrative actions are logged in `audit_logs`, and users retain control over listing visibility and notification preferences. Field survey and interview participation is strictly voluntary, anonymized prior to analysis, and free from deceptive incentives.

---

# CHAPTER 4: SYSTEM ANALYSIS AND DESIGN

## 4.1 Introduction

This chapter translates the validated requirements from Chapter 3 into formal architectural, behavioral, data, and interface specifications for ROOMIFY. It details the proposed system modules, multi-tier architecture, use case models, UML interaction and activity workflows, relational database schema, and responsive multi-viewport interface design.

## 4.2 Proposed System

ROOMIFY operates as an integrated, role-aware platform serving five user groups: **Tenants** (and unauthenticated **Guests**), **Property Owners (Landlords)**, **Verified Brokers (*Madalali*)**, **Furniture Shop Owners**, and **System Administrators**. Unauthenticated guests can explore clustered map pins, toggle between English and Swahili, and inspect public property or furniture details without friction. Authenticated tenants unlock personalized map preference filtering, favourite lists, viewing and room booking requests, mobile money payment tracking, real-time WebSocket chat, and generative AI room arrangement previews.

Property owners manage individual rooms or entire multi-unit residential buildings through a four-step listing wizard, authorize trusted *madalali* to market specific units, and manage incoming bookings via a dedicated owner dashboard. *Madalali* submit identification documents for administrative verification and receive transparent authorization badges on owner-approved listings. Furniture vendors pin shop locations on the marketplace map and link catalogue items directly into tenant room-planning workflows, while administrators oversee verification queues, platform analytics, and security audit logs.

## 4.3 System Architecture

ROOMIFY employs a **three-tier, stateless client-server architecture** combining RESTful HTTP/JSON APIs [15], STOMP-over-WebSocket real-time channels, and external cloud integrations. Figure 4.1 depicts the logical architecture, component boundaries, communication protocols, and data flows across all layers.

```mermaid
flowchart TB
    subgraph Clients["Presentation Tier — Shared Kotlin Multiplatform & Compose UI"]
        AND["Android Client\n(Jetpack Compose, Maps Compose,\nKtor Client, FCM Receiver)"]
        WEB["Web Client (Kotlin/Wasm)\n(Compose Web, Google Maps JS +\nMarkerClusterer, Vercel CDN)"]
    end

    subgraph Backend["Application Tier — Spring Boot 3.5.13 on Fly.io (Java 21)"]
        SEC["Spring Security & Stateless JWT Filter\n(RBAC, OAuth2, CORS, Audit Interceptor)"]
        CTRL["19 REST Controllers & WebSocket STOMP\n(Auth, Property, Room, Booking, Payment,\nChat, Dalali, Shop, Furniture, AI, Admin)"]
        SVC["Domain Services\n(AuthService, BookingService, AIService,\nMediaStorageService, NotificationService)"]
        REPO["Spring Data JPA Repositories"]
    end

    subgraph DataExt["Data & External Services Tier"]
        DB[("PostgreSQL 17.5\n(Users, Properties, Rooms,\nBookings, Shops, Furniture, Audit)")]
        GEMINI["Google Gemini API\n(Generative Room Arrangement)"]
        FCM["Firebase Cloud Messaging\n(Push Notifications)"]
        GMAPS["Google Maps Platform\n(Tiles, Geocoding, Places)"]
    end

    AND -- "HTTPS REST (JSON/JWT) + WSS (STOMP)" --> SEC
    WEB -- "HTTPS REST (JSON/JWT) + WSS (STOMP)" --> SEC
    AND -. "Map Tiles" .-> GMAPS
    WEB -. "Map Tiles & Clustering" .-> GMAPS
    SEC --> CTRL
    CTRL --> SVC
    SVC --> REPO
    REPO -- "JDBC / JPA" --> DB
    SVC -- "HTTPS (OkHttp)" --> GEMINI
    SVC -- "Firebase Admin SDK" --> FCM
    FCM -. "Push Alerts" .-> AND
```

**Figure 4.1: ROOMIFY Multi-Tier Cross-Platform System Architecture**

Figure 4.1 highlights two deliberate architectural strengths. First, centralizing authentication, RBAC, and validation inside the Spring Security JWT filter guarantees uniform security enforcement regardless of whether requests originate from Android or Web clients, aligning with service security best practices [14]. Second, isolating third-party integrations (`AIService`, `NotificationService`, `MediaStorageService`) behind domain service interfaces decouples core rental workflows from external vendor latency or future mobile money PSP upgrades.

## 4.4 Use Case Analysis

To define system boundaries and actor responsibilities clearly, Figure 4.2 models the primary interactions between ROOMIFY's five user roles and core platform capabilities.

```mermaid
flowchart LR
    T(["Tenant / Guest"])
    O(["Property Owner"])
    D(["Dalali (Broker)"])
    S(["Furniture Vendor"])
    A(["Administrator"])

    subgraph ROOMIFY["ROOMIFY System Boundary"]
        UC1(("UC1: Register & Authenticate"))
        UC2(("UC2: Explore Map & Filter Rooms"))
        UC3(("UC3: Request Viewing & Book Room"))
        UC4(("UC4: Real-Time Chat"))
        UC5(("UC5: Generate AI Room Layout"))
        UC6(("UC6: Post Property & Rooms"))
        UC7(("UC7: Authorize Dalali"))
        UC8(("UC8: Manage Shops & Furniture"))
        UC9(("UC9: Verify Users & Audit Logs"))
    end

    T --> UC1
    T --> UC2
    T --> UC3
    T --> UC4
    T --> UC5

    O --> UC1
    O --> UC4
    O --> UC6
    O --> UC7

    D --> UC1
    D --> UC4
    D --> UC6

    S --> UC1
    S --> UC4
    S --> UC8

    A --> UC1
    A --> UC9
```

**Figure 4.2: ROOMIFY System Use Case Diagram**

Figure 4.2 demonstrates clean separation of duties across marketplace roles while showing shared communication channels (`UC1`, `UC4`). Table 4.1 expands the six highest-priority use cases with their triggering actors, preconditions, and verifiable outcomes (extended specifications appear in Appendix H).

**Table 4.1: Summary of Core System Use Cases and Actor Interactions**

| Use Case ID | Use Case Name | Primary Actor(s) | Precondition | Postcondition / Outcome |
| :--- | :--- | :--- | :--- | :--- |
| **UC2** | Explore Map and Filter Rooms | Tenant, Guest | Internet connection; map viewport loaded | Clustered pins and room cards reflect active Region–District–*Mtaa*, price, and amenity filters. |
| **UC3** | Request Viewing and Book Room | Tenant | Authenticated user; room status is `AVAILABLE` | Booking record persisted (`PENDING`), mobile money reference captured, owner notified via FCM/in-app alert. |
| **UC5** | Generate AI Room Layout | Tenant, Owner | Authenticated user; valid room photo and furnishing prompt | Gemini API returns furnished room visualization rendered inside `AIRoomArrangerDialog`. |
| **UC6** | Post Property and Rooms | Owner, Verified Dalali | Authenticated `OWNER` or verified `DALALI` role | Property and child room records saved with GPS coordinates, images, amenities, and authorization flag. |
| **UC7** | Authorize Dalali | Property Owner | Active property owned by user; target broker exists | `owner_authorized` set to `true` and `dalali_id` bound, displaying verified agent badge to tenants. |
| **UC9** | Verify Users and Audit Logs | Administrator | Authenticated `ADMIN` or `SUPER_ADMIN` | User `verification_status` updated (`VERIFIED`/`REJECTED`) and immutable audit entry recorded. |

Table 4.1 confirms that every core actor workflow directly realizes functional requirements FR01–FR12 defined in Chapter 3.

## 4.5 System and Process Modelling

Three dynamic UML diagrams capture the most critical runtime workflows of ROOMIFY: geospatial discovery and booking, four-step property publishing, and generative AI room arrangement.

First, Figure 4.3 presents the sequence diagram for map-based room discovery, viewing reservation, and owner notification.

```mermaid
sequenceDiagram
    actor Tenant
    participant Client as KMP Client (Map & Booking UI)
    participant API as Spring Boot API (Room/Booking/Payment)
    participant DB as PostgreSQL
    participant FCM as Firebase Cloud Messaging

    Tenant->>Client: Apply Region/Mtaa & Price Filters
    Client->>API: GET /api/rooms?region=...&maxPrice=...
    API->>DB: Query available rooms with coordinates
    DB-->>API: Matching RoomResponseDTO list
    API-->>Client: 200 OK (JSON room markers)
    Client-->>Tenant: Render clustered pins & bottom card

    Tenant->>Client: Select Room & Submit Booking (Mobile Money)
    Client->>API: POST /api/bookings (JWT Bearer + Payload)
    API->>DB: Validate availability & insert Booking (PENDING)
    API->>DB: Record Payment intent & In-App Notification
    API->>FCM: Dispatch push alert to Owner token
    API-->>Client: 201 Created (Booking confirmation)
    Client-->>Tenant: Display booking reference & chat shortcut
```

**Figure 4.3: Sequence Diagram for Geospatial Room Discovery and Viewing Booking**

Figure 4.3 illustrates how client filtering remains lightweight via server-side parameterized queries, while booking creation atomically persists reservation state and triggers asynchronous owner notification without blocking the tenant's confirmation response.

Second, Figure 4.4 models the four-step property posting and verification activity workflow executed by landlords and brokers inside `PostRoom`.

```mermaid
flowchart TD
    Start([Start Property Posting]) --> RoleCheck{User Role?}
    RoleCheck -- "OWNER" --> Step1["Step 1: Property Type & Unit Structure\n(Single Room vs. Multi-Unit Building)"]
    RoleCheck -- "DALALI" --> VerCheck{Verification Status\n== VERIFIED?}
    VerCheck -- "No" --> Block["Prompt NIDA/License Verification\n& Halt Publication"] --> End([End])
    VerCheck -- "Yes" --> Step1
    Step1 --> Step2["Step 2: Geospatial Location\n(Map Pin, Region, District, Mtaa, Distance to Road)"]
    Step2 --> Step3["Step 3: Pricing, Viewing Fee, Amenities & Rules\n(TZS Rent, Water/Power, Security, Viewing Fee Flag)"]
    Step3 --> Step4["Step 4: Media Upload & Review\n(Multi-Image Upload via MediaStorageService)"]
    Step4 --> Valid{Required Fields\n& Coordinates Valid?}
    Valid -- "No" --> Step2
    Valid -- "Yes" --> Persist["POST /api/properties or /api/rooms\nPersist Entities & Set Owner Authorization"]
    Persist --> Live["Listing Published on Interactive Map"] --> End
```

**Figure 4.4: Activity Diagram for Four-Step Property Posting and Verification**

As Figure 4.4 shows, broker verification acts as an explicit quality gate before listing creation, preventing unverified agents from injecting fraudulent or duplicate rooms into the marketplace while guiding legitimate owners smoothly through spatial pin placement and transparent fee entry.

Third, Figure 4.5 models the generative AI room arrangement workflow handled by `AIController` and `AIService`.

```mermaid
sequenceDiagram
    actor User as Tenant / Owner
    participant UI as AIRoomArrangerDialog (KMP)
    participant AI as AIController & AIService
    participant Gemini as Google Gemini API

    User->>UI: Select Room Photo, Style, Furniture Items & Dimensions
    UI->>AI: POST /api/ai/arrange-room (JWT + Base64/Image URL + Prompt)
    AI->>AI: Downscale & validate image payload (< max token limit)
    AI->>Gemini: Generate furnished image (Primary Gemini Image Model)
    alt Primary Model Succeeds
        Gemini-->>AI: Generated Base64 furnished room image
    else Primary Model Unavailable / Rate Limited
        AI->>Gemini: Retry with Fallback Gemini Model
        Gemini-->>AI: Fallback furnished room image / layout plan
    end
    AI-->>UI: 200 OK (Arranged image + spatial guidance)
    UI-->>User: Render Before/After Preview & Save Option
```

**Figure 4.5: Sequence Diagram for Generative AI Room Arrangement Visualization**

Figure 4.5 highlights the built-in resilience of `AIService`: server-side image downscaling keeps mobile upload latency manageable, while an automatic fallback model chain prevents external API rate limits from breaking the user experience (directly fulfilling NFR05).

## 4.6 Database Design

ROOMIFY uses a normalized relational schema implemented in PostgreSQL 17.5 (`database/database.sql` and Spring Data JPA entities). Figure 4.6 presents the Crow's-Foot Entity-Relationship Diagram (ERD) covering the ten core entities governing users, properties, rooms, bookings, payments, messaging, and furniture commerce.

```mermaid
erDiagram
    USERS ||--o{ PROPERTIES : "owns"
    USERS ||--o{ ROOMS : "owns_or_manages"
    USERS ||--o{ BOOKINGS : "requests"
    USERS ||--o{ SHOPS : "operates"
    USERS ||--o{ CHAT_MESSAGES : "sends_receives"
    USERS ||--o{ REVIEWS : "writes"
    PROPERTIES ||--o{ ROOMS : "contains"
    ROOMS ||--o{ ROOM_IMAGES : "has"
    ROOMS ||--o{ BOOKINGS : "booked_in"
    ROOMS ||--o{ REVIEWS : "receives"
    BOOKINGS ||--o| PAYMENTS : "settled_by"
    SHOPS ||--o{ FURNITURE : "lists"

    USERS {
        bigint id PK
        varchar email UK
        varchar phone
        varchar role
        varchar verification_status
        varchar nida_number
    }
    PROPERTIES {
        bigint id PK
        bigint owner_id FK
        varchar name
        varchar property_type
        varchar region
        varchar district
        varchar mtaa
        double latitude
        double longitude
    }
    ROOMS {
        bigint id PK
        bigint property_id FK
        bigint owner_id FK
        bigint dalali_id FK
        varchar title
        decimal price
        varchar category
        varchar status
        boolean has_viewing_fee
        boolean owner_authorized
        double latitude
        double longitude
    }
    ROOM_IMAGES {
        bigint id PK
        bigint room_id FK
        varchar image_url
        boolean is_primary
    }
    BOOKINGS {
        bigint id PK
        bigint room_id FK
        bigint tenant_id FK
        date start_date
        date end_date
        decimal total_price
        varchar status
    }
    PAYMENTS {
        bigint id PK
        bigint booking_id FK
        varchar provider
        varchar reference_code UK
        decimal amount
        varchar status
    }
    SHOPS {
        bigint id PK
        bigint owner_id FK
        varchar name
        varchar region
        double latitude
        double longitude
    }
    FURNITURE {
        bigint id PK
        bigint shop_id FK
        varchar name
        varchar category
        decimal price
        varchar condition
    }
    CHAT_MESSAGES {
        bigint id PK
        bigint sender_id FK
        bigint receiver_id FK
        text content
        timestamp created_at
    }
    REVIEWS {
        bigint id PK
        bigint user_id FK
        bigint room_id FK
        int rating
        text comment
    }
```

**Figure 4.6: Crow's-Foot Entity-Relationship Diagram of the ROOMIFY Database**

Figure 4.6 demonstrates Third Normal Form (3NF) decomposition: separating `PROPERTIES` from `ROOMS` enables a single landlord to list an entire multi-unit residential compound while tracking individual room occupancy, pricing, images, and optional broker delegation (`dalali_id`, `owner_authorized`) independently. Supporting satellite tables (`property_images`, `room_amenities`, `room_rules`, `furniture_images`, `shop_images`, `favorites`, `notification_tokens`, `in_app_notifications`, `media_assets`, and `audit_logs`) extend this core schema without duplicating parent records. Table 4.2 summarizes the principal entities and integrity constraints.

**Table 4.2: Core Relational Database Entities and Structural Descriptions**

| Entity / Table | Primary Key | Key Foreign Keys | Domain Role & Key Constraints |
| :--- | :--- | :--- | :--- |
| `users` | `id` | — | Stores credentials, `role` (`TENANT`, `OWNER`, `DALALI`, `ADMIN`), `verification_status`, and optional `nida_number`; `email` unique. |
| `properties` | `id` | `owner_id → users(id)` | Represents parent buildings or compounds with Tanzanian `region`, `district`, `mtaa`, and GPS coordinates. |
| `rooms` | `id` | `property_id`, `owner_id`, `dalali_id` | Stores individual rentable units, TZS rent, `distance_from_road`, `has_viewing_fee`, `owner_authorized`, and availability `status`. |
| `bookings` | `id` | `room_id`, `tenant_id` | Tracks viewing appointments and lease reservations with date bounds and workflow state (`PENDING`, `CONFIRMED`, `CANCELLED`). |
| `payments` | `id` | `booking_id → bookings(id)` | Records mobile money provider, unique transaction `reference_code`, amount in TZS, and settlement state. |
| `shops` & `furniture` | `id` | `owner_id`, `shop_id` | Models geo-tagged local furniture vendors and inventory items linked to the marketplace map and AI arranger. |
| `chat_messages` & `reviews` | `id` | `sender_id`, `receiver_id`, `room_id` | Persists real-time conversation history and verified tenant ratings (`1–5` range check). |

Table 4.2 confirms that referential integrity, unique identity constraints, and explicit status enumerations protect data consistency across concurrent multi-role operations.

## 4.7 User Interface Design

Because over 99 percent of Tanzanian internet access occurs via smartphones [2], ROOMIFY adopts a **mobile-first, adaptive responsive interface** using Material 3 in Compose Multiplatform. On desktop viewports (≥ 900 dp), the primary discovery screen displays a persistent left preferences sidebar alongside a full-height interactive Google Map. On small smartphones (≤ 600 dp), the interface collapses the filter sidebar by default into a compact bottom sheet toggle, freeing maximum map area, enforcing edge-to-edge system bar and keyboard (IME) insets, and ensuring all interactive controls maintain ≥ 48 dp touch targets without horizontal clipping. Figure 4.7 illustrates the responsive wireframe structure across mobile and desktop viewports.

```mermaid
flowchart LR
    subgraph Mobile["Mobile Viewport (360–412 dp Portrait)"]
        MTop["Compact Top Bar\n(Logo | Language EN/SW | Role Pill)"]
        MMap["Interactive Clustered Map\n(Full Viewport Height, 100dvh)"]
        MSheet["Collapsible Bottom Sheet\n(Preferences Filter Handle |\nDashboard | Profile)"]
        MNav["Screen Navigation\n(Home | Map | Chat | Market | Profile)"]
        MTop --- MMap --- MSheet --- MNav
    end

    subgraph Desktop["Desktop / Web Viewport (≥ 900 dp)"]
        DTop["Top Navigation Bar\n(Brand | Rent | Furniture | Post Property | Chat | EN/SW | Account)"]
        subgraph DBody["Split Two-Pane Workspace"]
            DSide["Left Preferences Sidebar (320 dp)\n(Region/District/Mtaa, Price Slider,\nCategory Chips, Amenities)"]
            DMap["Expanded Google Map Canvas\n(Clustered Pins + Hover Cards +\nQuick Viewing CTA)"]
        end
        DTop --- DBody
    end
```

**Figure 4.7: Responsive Multi-Viewport Wireframe Architecture for Mobile and Web**

Figure 4.7 demonstrates how ROOMIFY prevents overlapping controls and hidden map details on compact screens while preserving rapid multi-filter productivity on desktop browsers. Notably, navigating away from the map route automatically unmounts and collapses the floating map overlay so that secondary screens (such as Property Details, 4-Step Posting Wizard, Chat, and Dashboards) render unobstructed. Additional prototype wireframe references and screenshot verification placeholders are catalogued in Appendix D.

---

# CHAPTER 5: CONCLUSION AND RECOMMENDATIONS

## 5.1 Introduction

This chapter summarizes mid-semester achievements on the ROOMIFY project, evaluates current progress against the four specific objectives, highlights technical and practical contributions, offers targeted recommendations, and outlines the execution plan for Semester 2.

## 5.2 Conclusion

Urban rental housing discovery in Tanzania suffers from fragmented informal listings, unverifiable brokers, non-transparent viewing fees, and disconnected furnishing workflows. During the first semester, this project rigorously analyzed these local challenges, synthesized peer-reviewed literature and Tanzanian market statistics, specified twelve traceable functional and six measurable non-functional requirements, and engineered a comprehensive cross-platform architecture for ROOMIFY. By uniting Kotlin Multiplatform and Compose Multiplatform clients with a Spring Boot, PostgreSQL, WebSocket, and Google Gemini backend, the design addresses both technical maintainability and local socio-economic realities—including Region–District–Mtaa spatial hierarchies, bilingual Swahili–English accessibility, owner-authorized *madalali*, and mobile-first ergonomics. The completed design models and operational foundational modules confirm that ROOMIFY is technically sound and positioned for full-scale testing and user evaluation in the second semester.

## 5.3 Achievement of Objectives

Mid-semester progress aligns cleanly with the project schedule across all four Specific Objectives:
- **SO1 (Requirements Specification — Achieved):** Stakeholder needs, regulatory constraints under the Tanzania PDPA (2022), and traceable requirements (FR01–FR12, NFR01–NFR06) have been fully specified.
- **SO2 (System Architecture, Database, and UI Design — Achieved):** The three-tier architecture, UML models, 3NF PostgreSQL schema, and mobile-first responsive UI wireframes are complete and verified.
- **SO3 (Implementation — Substantially In Progress):** Core Spring Boot controllers (19 endpoints), JWT security, PostgreSQL schema, KMP Android/Web clients, interactive maps, 4-step listing wizard, chat, furniture marketplace, and Gemini AI room arranger are implemented as an integrated prototype.
- **SO4 (Verification and Evaluation — Scheduled for Semester 2):** Automated test suites, ISO/IEC 25010 performance benchmarks, and structured User Acceptance Testing (UAT) with Dar es Salaam participants will be executed and reported in the final report.

## 5.4 Contributions

At the mid-semester stage, ROOMIFY delivers three primary contributions. First, it establishes a localized PropTech architecture that formalizes Tanzanian informal brokerage through explicit owner-authorization metadata rather than attempting to displace local *madalali* abruptly. Second, it introduces a unified housing-to-furnishing pipeline combining geo-tagged local furniture shops with generative AI room visualization. Third, it validates Kotlin Multiplatform and Compose Multiplatform as a practical, single-codebase strategy for delivering responsive Android and WebAssembly experiences tailored to mobile-dominant African markets.

## 5.5 Recommendations

Based on findings during analysis and early prototype testing, we recommend four actions for stakeholders and future engineering iterations:
1. **Standardize Digital Broker Verification:** Municipal authorities and real estate associations should establish an open verification registry allowing platforms like ROOMIFY to validate *madalali* credentials programmatically.
2. **Prioritize Low-Bandwidth Media Optimization:** Local PropTech developers should enforce client-side image compression and lazy tile loading to keep data costs minimal for prepaid mobile users.
3. **Adopt Bilingual Design from Inception:** Engineering teams building consumer platforms in Tanzania should externalize English and Swahili strings in sprint one rather than retrofitting localization late in development.
4. **Enforce Explicit Viewing-Fee Transparency:** Digital rental marketplaces should require mandatory upfront disclosure of viewing fees and refund conditions to curb tenant exploitation.

## 5.6 Future Work

Work in Semester 2 will concentrate on four concrete deliverables to transition ROOMIFY from mid-semester prototype to evaluated final system:
1. **Comprehensive System Testing and UAT:** Execute the full test matrix in Appendix F (unit, API integration, security penetration checks, load benchmarking against NFR01, and SUS usability testing with target Dar es Salaam tenants and landlords).
2. **Payment Service Provider (PSP) Sandbox Integration:** Connect `PaymentController` to a Tanzanian mobile money aggregator sandbox (e.g., Selcom, Pesapal, or AzamPay) to validate live webhook callbacks and automated booking confirmation.
3. **Offline Caching and Media Compression:** Add local caching for recently viewed rooms and client-side WebP/JPEG compression to improve resilience under intermittent 3G/4G connections.
4. **Final Production Hardening and Deployment:** Finalize Android APK release signing, Vercel Wasm optimization, and Fly.io production monitoring for the final project demonstration.

---

# REFERENCES

[1] National Bureau of Statistics (NBS) and Office of the Chief Government Statistician (OCGS), *2022 Population and Housing Census: Administrative Units Population Distribution Report and Housing Condition, Household Amenities and Assets Thematic Report*. Dodoma, Tanzania: United Republic of Tanzania, Dec. 2022. [Online]. Available: https://www.nbs.go.tz (accessed May 2026).

[2] Tanzania Communications Regulatory Authority (TCRA), *Communications Statistics Report: Quarter Ending December 2025*. Dar es Salaam, Tanzania: TCRA, 2025. [Online]. Available: https://www.tcra.go.tz (accessed May 2026).

[3] A. Panman and N. Lozano Gracia, "Making Room for Renters: Understanding and Supporting Rental Markets in the Global South — Evidence from Dar es Salaam, Tanzania," *World Bank Policy Research Working Paper*, no. 9579, Mar. 2021, doi: 10.1596/1813-9450-9579.

[4] M. H. Andreasen, G. McGranahan, G. Steel, and S. S. Khan, "Self-builder landlordism: Exploring the supply and production of private rental housing in Dar es Salaam and Mwanza," *Journal of Housing and the Built Environment*, vol. 36, pp. 1011–1031, 2021, doi: 10.1007/s10901-020-09792-y.

[5] F. Komu and S. Ramparsad, *Urban Rental Housing Markets in Tanzania: Rental Housing Supply Ecosystems in Dar es Salaam and Dodoma*. Parkview, South Africa: Centre for Affordable Housing Finance in Africa (CAHF), 2022. [Online]. Available: https://housingfinanceafrica.org (accessed May 2026).

[6] A. R. Mbumilla, P. Padayachee, P. M. Maweu, and O. Myslimi, "Factors affecting formalization initiative of real estate agents in Tanzania," *International Journal of Business Management and Economic Review (IJBMER)*, vol. 7, no. 2, pp. 1–16, 2024, doi: 10.35409/IJBMER.2024.3612.

[7] F. Nyanda, "The effect of proximity and spatial dependence on the house price index for Dar es Salaam," *International Journal of Housing Markets and Analysis*, vol. 17, no. 4, pp. 865–884, 2024, doi: 10.1108/IJHMA-09-2022-0136.

[8] A. C. Aydinoglu, R. Bovkir, I. Colkesen, E. C. Seyrek, and M. S. Bilgin, "Developing a mobile application with geo-analytic tools to perform real estate valuation within smart cities," *Survey Review*, vol. 57, no. 400, pp. 1–19, Mar. 2024, doi: 10.1080/00396265.2024.2324225.

[9] M. Stojkov, D. Dragan, and M. Mirković, "Code sharing techniques and architectural patterns in Kotlin Multiplatform Mobile applications," in *Proc. IEEE Zooming Innovation in Consumer Technologies Conference (ZINC)*, Novi Sad, Serbia, May 2023, pp. 132–137, doi: 10.1109/ZINC58345.2023.10173837.

[10] I. F. Afina, A. A. Ilham, and M. Yusuf, "Performance analysis of Kotlin Multiplatform on Android in a Model-View-Intent (MVI) architecture pattern," in *Proc. International Conference on Computer and Applications (ICCA)*, 2025, pp. 1–6, doi: 10.1109/ICCA66035.2025.11430736.

[11] S.-Y. Wang, W. Su, S. Chen, C.-Y. Tsai, M. Misztal, K. M. Cheng, A. Lin, Y. Chen, and M. Y. Chen, "RoomDreaming: Generative-AI approach to facilitating iterative, preliminary interior design exploration," in *Proc. 2024 CHI Conference on Human Factors in Computing Systems (CHI '24)*, Honolulu, HI, USA, May 2024, Art. no. 379, pp. 1–20, doi: 10.1145/3613904.3642901.

[12] J. Chen, Z. Shao, X. Zheng, K. Zhang, and J. Yin, "Integrating aesthetics and efficiency: AI-driven diffusion models for visually pleasing interior design generation," *Scientific Reports*, vol. 14, Art. no. 3496, Feb. 2024, doi: 10.1038/s41598-024-53318-3.

[13] A. F. Nugraha, H. Kabetta, I. K. S. Buana, and R. B. Hadiprakoso, "Performance and security comparison of JSON Web Tokens (JWT) and Platform Agnostic Security Tokens (PASETO) on RESTful APIs," in *Proc. IEEE International Conference on Cryptography, Informatics, and Cybersecurity (ICoCICs)*, Bogor, Indonesia, Aug. 2023, pp. 15–22, doi: 10.1109/ICoCICs58778.2023.10277377.

[14] A. R. Nasab, M. Shahin, S. A. H. Raviz, P. Liang, A. Mashmool, and V. Lenarduzzi, "An empirical study of security practices for microservices systems," *Journal of Systems and Software*, vol. 198, Art. no. 111563, Apr. 2023, doi: 10.1016/j.jss.2022.111563.

[15] R. Fielding, M. Nottingham, and J. Reschke, "HTTP Semantics," Internet Engineering Task Force (IETF), RFC 9110, Jun. 2022, doi: 10.17487/RFC9110.

[16] *Systems and software engineering — Systems and software Quality Requirements and Evaluation (SQuaRE) — Product quality model*, ISO/IEC Standard 25010:2023, International Organization for Standardization, Nov. 2023.

[17] K. Cholaraja, V. M, S. D. B, R. M. V. S, and R. N. S, "Justrent (A House Rental Management System)," in *Proc. 10th International Conference on Advanced Computing and Communication Systems (ICACCS)*, Coimbatore, India, Mar. 2024, vol. 1, pp. 2483–2487, doi: 10.1109/ICACCS60874.2024.10717280.

[18] S. S. Diaz, J. R. M. C. Layos, C. A. O. Pagaduan, R. L. G. Sarmiento, A. G. T. Sison, and E. A. Serrano, "RoomMeet: A Renting Mobile Application," in *Proc. ACM International Conference*, 2024, doi: 10.1145/3654522.3654606.

[19] A. L. Monteverde, J. J. S. Maderazo, K. C. M. Cruz, and N. A. Magnaye, "A web-based rental house smart finder using rapid application development basis for evaluation of ISO 25010," *International Journal of Management*, vol. 1, no. 1, pp. 1–12, Apr. 2023, doi: 10.54536/ijm.v1i1.1464.

[20] United Republic of Tanzania, *The Personal Data Protection Act, 2022* (Act No. 11 of 2022). Dodoma, Tanzania: Government Printer, Nov. 2022. [Online]. Available: https://www.parliament.go.tz (accessed May 2026).

---

# APPENDICES

## Appendix A: Requirements Elicitation Questionnaire

**Target Respondents:** Prospective urban tenants (university students, young professionals), landlords, local brokers (*madalali*), and furniture vendors in Dar es Salaam.  
**Estimated Time:** 5 minutes (Anonymous; compliant with Tanzania PDPA 2022).

**Section 1: Respondent Profile**
1. Primary role: `[ ] Tenant / Student`  `[ ] Property Owner / Landlord`  `[ ] Dalali (Broker)`  `[ ] Furniture Shop Owner`
2. District of residence/operation: `[ ] Kinondoni`  `[ ] Ubungo`  `[ ] Ilala`  `[ ] Temeke`  `[ ] Kigamboni`  `[ ] Other`
3. Primary device used to search for services online: `[ ] Android Smartphone`  `[ ] iPhone`  `[ ] Laptop / Desktop`
4. Preferred application language: `[ ] English`  `[ ] Kiswahili`  `[ ] Both`

**Section 2: Current Rental & Furnishing Challenges (1 = Strongly Disagree, 5 = Strongly Agree)**
5. Finding an accurate room location and walking distance to the main road is difficult today. `(1 - 2 - 3 - 4 - 5)`
6. Unclear or non-refundable viewing fees reduce my trust in current rental listings. `(1 - 2 - 3 - 4 - 5)`
7. Knowing whether a *dalali* is officially authorized by the landlord would increase my confidence. `(1 - 2 - 3 - 4 - 5)`
8. After renting a room, finding nearby furniture shops and estimating whether furniture fits my room is time-consuming. `(1 - 2 - 3 - 4 - 5)`

**Section 3: Feature Prioritization for ROOMIFY**
9. Which features are most valuable to you? *(Select all that apply)*
   - `[ ]` Interactive map with exact *Mtaa* pin and distance from road
   - `[ ]` Verified owner-authorized *dalali* badge
   - `[ ]` Transparent upfront viewing fee & monthly rent display
   - `[ ]` In-app chat with landlord/broker without exposing personal phone number initially
   - `[ ]` Mobile money booking payment tracking (M-Pesa, Airtel Money, Mixx by Yas, HaloPesa, AzamPesa)
   - `[ ]` Nearby furniture shops map and AI room furnishing preview
10. Open comment: What single improvement would most simplify renting or listing a room in Tanzania?

---

## Appendix B: Semi-Structured Stakeholder Interview Guide

1. **For Landlords (Self-Builder Property Owners):**
   - How do you currently advertise vacant single rooms or self-contained units?
   - What challenges arise when working with informal *madalali* (e.g., unauthorized price markups, duplicate postings)?
   - What information would you expect before approving a tenant's viewing or booking request digitally?
2. **For Local Brokers (*Madalali*):**
   - How do you coordinate viewings across multiple landlords within your *Mtaa*?
   - Would an owner-authorized digital badge and verified profile help you close legitimate rentals faster?
3. **For Furniture Shop Owners:**
   - How do new tenants currently discover your workshop or showroom?
   - What product attributes (dimensions, material, price in TZS, delivery radius) are most essential when listing furniture online?

---

## Appendix C: Informed Consent and Ethical Clearance Template

**Project Title:** Design and Development of a Cross-Platform Geospatial Housing and Furnishing Marketplace for Tanzania (ROOMIFY)  
**Institution:** Department of Computer Science and Engineering, CoICT, University of Dar es Salaam  

**Participant Information:** You are invited to participate voluntarily in an academic requirements-gathering and usability study for the ROOMIFY Final Year Project. No sensitive personal identifiers (such as NIDA numbers or mobile money PINs) will be collected during surveys or interviews. In accordance with the Tanzania Personal Data Protection Act, 2022 (Act No. 11 of 2022), all responses will be anonymized, stored securely on password-protected devices, and used solely for academic analysis and system improvement. You may withdraw at any time without penalty.

**Consent Statement:** I confirm that I have read and understood the study purpose and voluntarily agree to participate.  
- Participant Initials / Code: `____________`   Date: `____ / ____ / 2026`  
- Researcher Signature: `____________________`   Date: `____ / ____ / 2026`

---

## Appendix D: Prototype UI Wireframes and Screenshot Index

*(Insert high-resolution, cropped prototype screenshots exported from Android Emulator and Web Browser before final submission. Keep a maximum of 6 key screenshots in main chapters of the Final Report and archive supplementary screens here.)*

| Ref. ID | Screen / Component | Source Code Path | Target Viewport |
| :--- | :--- | :--- | :--- |
| **UI-D1** | Mobile Clustered Map & Collapsible Preferences Bottom Sheet | `FRONTEND/webApp/.../roomify-map.js` & `MapContent.kt` | Mobile (360×800 dp) |
| **UI-D2** | Desktop Split-Pane Map Discovery & Preferences Sidebar | `FRONTEND/shared/.../App.kt` & `roomify-map.js` | Desktop (1440×900 px) |
| **UI-D3** | Four-Step Property Posting Wizard (Single Room / Multi-Unit) | `FRONTEND/shared/.../PostRoom.kt` | Mobile & Web |
| **UI-D4** | Property Details, Viewing Request & Mobile Money Checkout | `FRONTEND/shared/.../PropertyDetailsScreen.kt` & `BookingScreen.kt` | Mobile & Web |
| **UI-D5** | Real-Time Chat & Bilingual (EN/SW) Dashboard Views | `FRONTEND/shared/.../ChatScreen.kt` & `OwnerDashboardScreen.kt` | Mobile & Web |
| **UI-D6** | Furniture Marketplace Map & AI Room Arranger Dialog | `FRONTEND/shared/.../MarketMapScreen.kt` & `AIRoomArrangerDialog.kt` | Mobile & Web |

---

## Appendix E: Key Source Code Excerpts and Repository Link

**Project Repository URL:** `[Insert GitHub / GitLab Repository URL here before submission]`

### Excerpt E.1: Generative AI Room Arrangement Fallback Logic (`AIService.java`)

```java
// BACKEND/src/main/java/com/ROOMIFY/Roomify/service/AIService.java
public Map<String, Object> arrangeRoom(String imageBase64, String prompt) {
    String resizedBase64 = downscaleImageIfNeeded(imageBase64, MAX_IMAGE_DIM);
    List<String> candidateModels = List.of(primaryImageModel, fallbackImageModel);
    for (String model : candidateModels) {
        Optional<String> generated = invokeGeminiImageApi(model, resizedBase64, prompt);
        if (generated.isPresent()) {
            return Map.of("status", "success", "model", model, "image", generated.get());
        }
    }
    throw new IllegalStateException("All configured Gemini room arrangement models failed.");
}
```

### Excerpt E.2: Multi-Role Room Entity with Tanzanian Geospatial & Broker Authorization Fields (`Room.java` / `database.sql`)

```sql
-- database/database.sql (Core geospatial & broker-authorization columns)
CREATE TABLE rooms (
    id BIGSERIAL PRIMARY KEY,
    property_id BIGINT REFERENCES properties(id) ON DELETE SET NULL,
    owner_id BIGINT NOT NULL REFERENCES users(id),
    dalali_id BIGINT REFERENCES users(id),
    region VARCHAR(100), district VARCHAR(100), mtaa VARCHAR(150),
    latitude DOUBLE PRECISION, longitude DOUBLE PRECISION,
    distance_from_road DOUBLE PRECISION,
    price NUMERIC(12, 2) NOT NULL,
    has_viewing_fee BOOLEAN DEFAULT FALSE,
    owner_authorized BOOLEAN DEFAULT FALSE,
    status VARCHAR(30) DEFAULT 'AVAILABLE'
);
```

### Excerpt E.3: Route-Aware Map Overlay Lifecycle Guard (`App.kt`)

```kotlin
// FRONTEND/shared/src/commonMain/kotlin/org/com/App.kt
val showMapChrome = currentScreen == Screen.HOME ||
    currentScreen == Screen.MAP ||
    currentScreen == Screen.RENTALS
if (!showMapChrome) {
    hideExternalWebMapOverlay()
}
```

---

## Appendix F: Mid-Semester Test Plan and Traceability Matrix

To establish the golden thread toward Semester 2 evaluation (SO4), Table F.1 maps each functional and non-functional requirement to its planned verification test cases.

| Test ID | Linked Req. | Test Scenario & Method | Expected Result | Mid-Sem Status |
| :--- | :---: | :--- | :--- | :---: |
| **TC01** | FR01, NFR02 | Register `TENANT` and `DALALI`, login via JWT, access admin endpoint with tenant token. | Registration/login return 200 + valid JWT; unauthorized admin access returns HTTP 403. | Automated test drafted |
| **TC02** | FR02, NFR03 | Toggle language EN ↔ SW on 360 dp phone and 1440 px desktop viewports. | All labels translate cleanly with zero clipped buttons or text overflow. | Verified on prototype |
| **TC03** | FR03, NFR01 | Query `/api/rooms` by Dar es Salaam region, district, *Mtaa*, and max rent. | Map clusters update accurately; API p95 response ≤ 500 ms. | Prototype verified; load test Sem 2 |
| **TC04** | FR04, FR05 | Submit 4-step multi-unit property via `PropertyPostingWizardBackendTest` as owner and unverified broker. | Owner listing persists cleanly; unverified broker blocked until verified. | Backend test passing |
| **TC05** | FR06, FR07 | Create booking with M-Pesa/Airtel Money selection; verify owner notification. | Booking created (`PENDING`), payment intent logged, FCM/in-app alert queued. | Integration test Sem 2 |
| **TC06** | FR08 | Exchange STOMP WebSocket chat messages between Android and Web sessions. | Messages deliver in < 1 s and persist in `chat_messages`. | Prototype verified |
| **TC07** | FR09, FR10 | Browse furniture shop pin and submit room photo + items to `/api/ai/arrange-room`. | Furnished visualization returns cleanly; fallback triggers if primary model fails. | Prototype verified |
| **TC08** | FR12, NFR05 | Approve pending broker in Admin Dashboard and inspect `audit_logs`. | Broker badge updates to `VERIFIED`; immutable audit record persisted. | Verification Sem 2 |

---

## Appendix G: Project Work Plan, Gantt Chart, and Budget

### G.1 Project Schedule (Semesters 1 & 2)

| Phase / Activity | Month 1 | Month 2 | Month 3 | Month 4 | Month 5 | Month 6 | Month 7 | Month 8 |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| Literature Review & Problem Definition | ██ | ██ | | | | | | |
| Requirements Elicitation (Surveys & Interviews) | | ██ | ██ | | | | | |
| System Architecture, UML & Database Design | | | ██ | ██ | | | | |
| Core Backend & KMP Prototype Sprints | | | | ██ | ██ | | | |
| **Mid-Semester Report & Defense** | | | | **◆** | | | | |
| PSP Sandbox, Offline Caching & UI Polish | | | | | ██ | ██ | | |
| System, Security & Load Testing (ISO 25010) | | | | | | ██ | ██ | |
| Field UAT (Dar es Salaam Stakeholders) | | | | | | | ██ | |
| Final Report Writing & Final Defense | | | | | | | ██ | **◆** |

### G.2 Estimated Project Budget (Tanzanian Shillings — TZS)

| Item Description | Quantity / Duration | Unit Cost (TZS) | Total (TZS) |
| :--- | :--- | ---: | ---: |
| Mobile Internet & Field Data Bundles (Testing & Surveys) | 8 Months | 30,000 | 240,000 |
| Cloud Hosting & Domain Allowance (Fly.io / PostgreSQL / DNS) | 6 Months | 25,000 | 150,000 |
| API Usage Reserve (Google Maps / Gemini Developer Quota) | Project Lifecycle | 80,000 | 80,000 |
| Printing, Binding & Stationery (Mid-Sem & Final Reports) | 4 Copies | 20,000 | 80,000 |
| Local Transport for Field Data Collection (Dar es Salaam) | Field Visits | 50,000 | 50,000 |
| **Total Estimated Budget** | | | **600,000** |

---

## Appendix H: Extended Use Case Specifications and Data Dictionary

### H.1 Extended Use Case Specification: UC6 — Post Property and Rooms

- **Primary Actor:** Property Owner (`OWNER`) or Verified Broker (`DALALI`).
- **Preconditions:** User is logged in with a valid JWT; if role is `DALALI`, `verification_status` must equal `VERIFIED`.
- **Main Success Scenario:**
  1. Actor opens the 4-step Property Posting Wizard (`PostRoom`).
  2. Actor selects property type (Single Room, Self-Contained, Apartment, House, or Office/Frame) and unit count.
  3. Actor pins coordinates on the map and selects Tanzania Region, District, *Mtaa*, and approximate distance from main road.
  4. Actor enters monthly rent (TZS), amenities, house rules, and explicit viewing-fee flag/amount.
  5. Actor uploads property and room photographs via `MediaController`.
  6. System validates mandatory fields, persists parent `properties` and child `rooms` rows, and publishes the unit(s) immediately to the geospatial map.
- **Alternative / Exception Flows:**
  - *E1 (Unverified Broker):* System displays verification status prompt and restricts listing publication until approved by `ADMIN`.
  - *E2 (Missing Coordinates):* System highlights Step 2 map pin selector and prevents invalid zero-coordinate submission.

### H.2 Core Data Dictionary Excerpt (`rooms` Table)

| Column Name | SQL Type | Nullable | Constraints / Description |
| :--- | :--- | :---: | :--- |
| `id` | `BIGSERIAL` | No | Primary key uniquely identifying each rentable room/unit. |
| `property_id` | `BIGINT` | Yes | Foreign key referencing parent `properties(id)` for multi-unit buildings. |
| `owner_id` | `BIGINT` | No | Foreign key referencing `users(id)` of the legal property owner. |
| `dalali_id` | `BIGINT` | Yes | Foreign key referencing `users(id)` of an assigned broker, if applicable. |
| `region`, `district`, `mtaa` | `VARCHAR(100–150)` | Yes | Tanzanian three-level administrative location hierarchy. |
| `latitude`, `longitude` | `DOUBLE PRECISION` | Yes | WGS-84 geographic coordinates rendered on Android and Web maps. |
| `distance_from_road` | `DOUBLE PRECISION` | Yes | Estimated distance (meters/km) from nearest primary road. |
| `price` | `NUMERIC(12,2)` | No | Monthly rental fee in Tanzanian Shillings (TZS). |
| `has_viewing_fee` | `BOOLEAN` | No | Explicit disclosure flag indicating whether a viewing fee applies. |
| `owner_authorized` | `BOOLEAN` | No | True when the property owner has explicitly authorized broker representation. |
| `status` | `VARCHAR(30)` | No | Lifecycle status (`AVAILABLE`, `BOOKED`, `OCCUPIED`, `INACTIVE`). |
