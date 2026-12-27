package com.example.data.sources

data class ReferenceSource(
    val name: String,
    val url: String,
    val focus: String,
    val type: String,
    val description: String
)

/**
 * Curated directory of established public fact-checking networks and primary-source agencies.
 * Distinct from ML text classification and never claims to have verified a specific article unless the user checks it.
 */
object SourceDirectory {
    val publicSources: List<ReferenceSource> = listOf(
        ReferenceSource(
            name = "Reuters Fact Check",
            url = "https://www.reuters.com/fact-check/",
            focus = "Global News & Media Verification",
            type = "Fact-Check Network",
            description = "IFCN-signatory editorial desk verifying viral claims, manipulated media, and breaking news statements."
        ),
        ReferenceSource(
            name = "AP Fact Check",
            url = "https://apnews.com/hub/ap-fact-check",
            focus = "International Reporting & Public Claims",
            type = "Wire Service",
            description = "Associated Press verification desk cross-referencing statements against primary documents and official transcripts."
        ),
        ReferenceSource(
            name = "Snopes",
            url = "https://www.snopes.com/",
            focus = "Viral Claims & Urban Legends",
            type = "Fact-Check Archive",
            description = "Independent fact-checking archive investigating viral social media rumors, hoaxes, and misleading headlines."
        ),
        ReferenceSource(
            name = "FactCheck.org",
            url = "https://www.factcheck.org/",
            focus = "Policy, Politics & Science",
            type = "Nonpartisan Project",
            description = "Annenberg Public Policy Center project examining factual accuracy of public policy and health claims."
        ),
        ReferenceSource(
            name = "AFP Fact Check",
            url = "https://factcheck.afp.com/",
            focus = "Global Digital Investigation",
            type = "Wire Service",
            description = "Agence France-Presse international network verifying visual media and multilingual online claims."
        ),
        ReferenceSource(
            name = "PolitiFact",
            url = "https://www.politifact.com/",
            focus = "Civic & Legislative Claims",
            type = "Fact-Check Archive",
            description = "Independent fact-checking newsroom evaluating public statements against legislation and empirical data."
        ),
        ReferenceSource(
            name = "World Health Organization",
            url = "https://www.who.int/",
            focus = "Public Health & Epidemiology",
            type = "Primary Agency",
            description = "Primary international source for peer-reviewed health guidance, outbreak bulletins, and clinical updates."
        ),
        ReferenceSource(
            name = "NASA",
            url = "https://www.nasa.gov/",
            focus = "Space & Earth Science",
            type = "Primary Agency",
            description = "Official source for space mission findings, satellite climate telemetry, and planetary research releases."
        ),
        ReferenceSource(
            name = "PubMed",
            url = "https://pubmed.ncbi.nlm.nih.gov/",
            focus = "Peer-Reviewed Biomedical Literature",
            type = "Academic Index",
            description = "Searchable U.S. National Library of Medicine database for checking actual published medical studies."
        )
    )
}
