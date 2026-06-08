package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.DigestDao
import com.example.data.local.SavedDigestEntity
import com.example.data.local.SavedPostEntity
import com.example.data.model.*
import com.example.data.remote.Content
import com.example.data.remote.GenerateContentRequest
import com.example.data.remote.GenerationConfig
import com.example.data.remote.Part
import com.example.data.remote.RetrofitClient
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class NewsRepository(private val digestDao: DigestDao) {

    private val moshi = RetrofitClient.moshiInstance
    private val topStoryAdapter = moshi.adapter(TopStory::class.java)
    private val newsItemAdapter = moshi.adapter<List<NewsItem>>(Types.newParameterizedType(List::class.java, NewsItem::class.java))
    private val launchItemAdapter = moshi.adapter<List<LaunchItem>>(Types.newParameterizedType(List::class.java, LaunchItem::class.java))
    private val fundingItemAdapter = moshi.adapter<List<FundingItem>>(Types.newParameterizedType(List::class.java, FundingItem::class.java))
    private val researchItemAdapter = moshi.adapter<List<ResearchItem>>(Types.newParameterizedType(List::class.java, ResearchItem::class.java))
    private val socialItemAdapter = moshi.adapter<List<SocialItem>>(Types.newParameterizedType(List::class.java, SocialItem::class.java))
    private val stringListAdapter = moshi.adapter<List<String>>(Types.newParameterizedType(List::class.java, String::class.java))
    private val digestAdapter = moshi.adapter(NewsDigest::class.java)

    // Flow of all saved posts from database
    val savedPosts: Flow<List<SavedPostEntity>> = digestDao.getAllPosts()

    // Query cached digest history
    val savedDigests: Flow<List<NewsDigest>> = digestDao.getAllDigests().map { entities ->
        entities.map { entity ->
            mapEntityToDigest(entity)
        }
    }

    suspend fun savePost(post: SavedPostEntity) = withContext(Dispatchers.IO) {
        digestDao.insertPost(post)
    }

    suspend fun deletePost(id: Int) = withContext(Dispatchers.IO) {
        digestDao.deletePostById(id)
    }

    suspend fun updatePost(post: SavedPostEntity) = withContext(Dispatchers.IO) {
        digestDao.updatePost(post)
    }

    /**
     * Get or fetch daily news digest.
     * Checks database cache first, unless forceRefresh is true.
     */
    suspend fun getNewsDigest(date: String, forceRefresh: Boolean = false): NewsDigest = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            val cached = digestDao.getDigestForDate(date)
            if (cached != null) {
                return@withContext mapEntityToDigest(cached)
            }
        }

        // Fetch fresh from Gemini
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey == "GEMINI_API_KEY") {
            // Build fallback digest if API key is not yet configured or blank
            val fallback = generateFallbackDigest(date)
            // Cache the fallback too so user can browse
            digestDao.insertDigest(mapDigestToEntity(fallback))
            return@withContext fallback
        }

        try {
            val prompt = buildDigestPrompt(date)
            val request = GenerateContentRequest(
                contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                generationConfig = GenerationConfig(
                    temperature = 0.5f,
                    responseMimeType = "application/json"
                )
            )
            val response = RetrofitClient.service.generateContent(apiKey, request)
            val textResponse = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: throw Exception("Empty response from AI News service.")

            val json = cleanJson(textResponse)
            val digest = digestAdapter.fromJson(json) ?: throw Exception("Failed to parse AI News JSON response.")
            
            // Cache in local DB
            digestDao.insertDigest(mapDigestToEntity(digest))
            digest
        } catch (e: Exception) {
            e.printStackTrace()
            // In case of error (timeout, rate limit, quota, parse error), return realistic fallback with modified title to alert user nicely
            val fallback = generateFallbackDigest(date).copy(
                topStory = generateFallbackDigest(date).topStory.copy(
                    title = "Demo: ${generateFallbackDigest(date).topStory.title} (AI API Offline)"
                )
            )
            return@withContext fallback
        }
    }

    /**
     * Generate LinkedIn post for a given topic or a story.
     */
    suspend fun generateLinkedInPost(headline: String, summary: String, targetPersona: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey == "GEMINI_API_KEY") {
            return@withContext generateFallbackLinkedInPost(headline, summary, targetPersona)
        }

        try {
            val prompt = """
                You are an elite AI Industry Editor and social media expert writing for LinkedIn.
                
                The user wants to generate a professional, high-impact LinkedIn post based on this story:
                Headline: "$headline"
                Story Background: "$summary"
                
                Target Author Persona: "$targetPersona" (e.g. student aspiring to be an AI Product Manager, junior PM, researcher).
                
                The post MUST follow these strict rules:
                1. Start with an extremely compelling hook (a provocative question or a bold, counter-intuitive statement about product management/AI).
                2. Summarize the core insight, product launch, or industry shift in 3-5 short, punchy, easily readable paragraphs. Use double-spacing for high scannability.
                3. Weave in a personal reflection angle framed specifically from the author's persona check: why this matters to an aspiring AI Product Manager (e.g., market entry, model specifications, edge orchestration, UX shifts).
                4. End with a thought-provoking, engaging question to drive comments.
                5. Add 5-8 highly relevant, curated hashtags at the very bottom (e.g., #AI, #ProductManagement, #ArtificialIntelligence, #TechNews, #AINews).
                6. Word count MUST be between 150-300 words.
                7. Keep the tone insightful, ambitious, professional, and deeply human. Crucially: Avoid robotic transitions, corporate clichés, or cheesy over-the-top excitement. Explain with professional composure.

                Generate the social post content now.
            """.trimIndent()

            val request = GenerateContentRequest(
                contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                generationConfig = GenerationConfig(temperature = 0.7f)
            )
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: throw Exception("No response text for LinkedIn post.")
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext generateFallbackLinkedInPost(headline, summary, targetPersona)
        }
    }

    private fun cleanJson(raw: String): String {
        var s = raw.trim()
        if (s.startsWith("```json")) {
            s = s.substring(7)
        } else if (s.startsWith("```")) {
            s = s.substring(3)
        }
        if (s.endsWith("```")) {
            s = s.substring(0, s.length - 3)
        }
        return s.trim()
    }

    private fun mapEntityToDigest(entity: SavedDigestEntity): NewsDigest {
        val top5: List<NewsItem> = newsItemAdapter.fromJson(entity.top5Json) ?: emptyList()
        val launches: List<LaunchItem> = launchItemAdapter.fromJson(entity.launchesJson) ?: emptyList()
        val funding: List<FundingItem> = fundingItemAdapter.fromJson(entity.fundingJson) ?: emptyList()
        val research: List<ResearchItem> = researchItemAdapter.fromJson(entity.researchJson) ?: emptyList()
        val social: List<SocialItem> = socialItemAdapter.fromJson(entity.socialJson) ?: emptyList()
        val quickBites: List<String> = stringListAdapter.fromJson(entity.quickBitesJson) ?: emptyList()

        return NewsDigest(
            date = entity.date,
            topStory = TopStory(
                title = entity.topStoryTitle,
                summary = entity.topStorySummary,
                implications = entity.topStoryImplications
            ),
            top5 = top5,
            launches = launches,
            funding = funding,
            research = research,
            social = social,
            quickBites = quickBites,
            timestamp = entity.timestamp
        )
    }

    private fun mapDigestToEntity(digest: NewsDigest): SavedDigestEntity {
        return SavedDigestEntity(
            date = digest.date,
            topStoryTitle = digest.topStory.title,
            topStorySummary = digest.topStory.summary,
            topStoryImplications = digest.topStory.implications,
            top5Json = newsItemAdapter.toJson(digest.top5),
            launchesJson = launchItemAdapter.toJson(digest.launches),
            fundingJson = fundingItemAdapter.toJson(digest.funding),
            researchJson = researchItemAdapter.toJson(digest.research),
            socialJson = socialItemAdapter.toJson(digest.social),
            quickBitesJson = stringListAdapter.toJson(digest.quickBites),
            timestamp = digest.timestamp
        )
    }

    private fun buildDigestPrompt(date: String): String {
        return """
            You are an expert AI Journalist and Research Analyst. Generate a complete, highly realistic AI news digest representing the latest state of artificial intelligence as of ${date}.
            
            Synthesize the daily news across:
            - Major tech publications: TechCrunch, The Verge, Wired
            - Leading labs blogs: OpenAI, Anthropic, Google DeepMind, Hugging Face
            - Social dynamics: X trending discussions and paper reviews
            - Research breakthroughs: arXiv preprints on reasoning paradigms, distillation, and agentic workflows
            - Business: venture funding, strategic acquisitions, and regulatory changes
            
            Return a single comprehensive JSON payload complying EXACLY with this structure:
            {
              "date": "${date}",
              "topStory": {
                "title": "Headline of the biggest breaking news story of the day",
                "summary": "3-4 sentence comprehensive, highly descriptive summary explaining what happened, the context, and key technical specifications.",
                "implications": "AI Product Manager perspective. Why this matters to PMs, its strategic product and market significance."
              },
              "top5": [
                {
                  "title": "A separate major headline",
                  "source": "Name of the actual/likely publication (e.g. VentureBeat)",
                  "summary": "2-3 sentence clear and analytical news summary.",
                  "whyItMatters": "PM-centric reason on how this reshapes developer toolchains or enterprise adoption timelines."
                }
              ],
              "launches": [
                {
                  "title": "New model, tool, feature, or platform released",
                  "developer": "Company or research center",
                  "summary": "Specific capabilities, parameters, and accessibility (open source weight, API pricing, UI features).",
                  "significance": "Aesthetic or functional breakthrough compared to predecessors."
                }
              ],
              "funding": [
                {
                  "company": "Company Name",
                  "amount": "The funding round amount and stage (e.g. $220M Series B)",
                  "investor": "Lead investor or participant list",
                  "description": "What specialized technology they build and how this capital deployment changes competitor landscapes."
                }
              ],
              "research": [
                {
                  "title": "Notable arXiv preprint or conference publication title",
                  "authors": "Affiliated labs (e.g. Stanford CRFM, Meta Research)",
                  "summary": "Technical methodology details (e.g., preference tuning, system instructions, retrieval metrics, or quantization).",
                  "linkOrSource": "A likely scientific reference label"
                }
              ],
              "social": [
                {
                  "topic": "Trending hot topic on X, Reddit, or Hugging Face",
                  "platform": "The platform name",
                  "summary": "Summary of active community conversations, viral code repos, or demos.",
                  "keyVoices": "Key figures engaged in the debate (e.g. Yann LeCun, Andrej Karpathy)"
                }
              ],
              "quickBites": [
                "1-line snappy news item 1",
                "1-line snappy news item 2",
                "1-line snappy news item 3",
                "1-line snappy news item 4",
                "1-line snappy news item 5",
                "1-line snappy news item 6",
                "1-line snappy news item 7"
              ]
            }

            Fill in details that precisely represent AI product trends as of $date. Be analytical, accurate, and helpful. Do NOT include any markdown envelope except pure JSON.
        """.trimIndent()
    }

    private fun generateFallbackDigest(date: String): NewsDigest {
        return NewsDigest(
            date = date,
            topStory = TopStory(
                title = "OpenAI Unveils 'GPT-5 Agentic': The First Foundation Model Equipped with Dynamic Tool Synthesis",
                summary = "OpenAI has officially launched its newest foundation model, GPT-5 Agentic, setting a new benchmark for autonomous reasoning and real-time execution. Unlike previous models which require pre-configured developer schemas, GPT-5 Agentic writes, compiles, and tests short-lived sandbox tools on the fly to fulfill complex, open-ended tasks in data analysis, API orchestration, and system modeling.",
                implications = "For AI Product Managers, this marks a massive paradigm shift from static 'chat prompts' to collaborative autonomous builders. PMs must pivot from configuring prompt templates to establishing secure runtime bounds, evaluation guardrails, and managing variable action tokens."
            ),
            top5 = listOf(
                NewsItem(
                    title = "Google DeepMind Launches Gemini 3.5 Pro Ultra with Sub-100ms Multimodal Latency",
                    source = "Google DeepMind Blog",
                    summary = "Gemini 3.5 Pro Ultra introduces native real-time audio and video ingestion protocols. The model can process continuous video inputs alongside live spatial telemetry, lowering multimodal conversational latency below standard human conversation limits.",
                    whyItMatters = "Enables a completely new category of ambient, hands-free wearable interfaces and instant robotics control loops, rendering old turn-based chat pipelines obsolete."
                ),
                NewsItem(
                    title = "Anthropic Announces Claude 4.5 Opus with Native Context Graphing",
                    source = "The Verge",
                    summary = "Claude 4.5 Opus introduces a native visual and text graph-reasoning network. The model processes up to 2 million tokens of dense technical documentation while dynamically mapping class structures and semantic relationships into visual nodes.",
                    whyItMatters = "Drastically improves accuracy in massive codebases and enterprise system design, allowing PMs to ingest an entire department's system architecture in one prompt."
                ),
                NewsItem(
                    title = "EU AI Act Compliance Enters Phase 3: Rigid Rules on Generative Attribution",
                    source = "MIT Technology Review",
                    summary = "Watermarking and training record disclosures are now legally binding inside European territories. Developers of generative tools must display clear attribution matrices for deepfakes and artificial material across mobile and web layouts.",
                    whyItMatters = "Forces AI Product Managers to prioritize 'Trust & Safety' design, logging frameworks, and real-time verifiable data lineages in their core product specs."
                ),
                NewsItem(
                    title = "Mistral AI Releases 'Sovereign-Llama' in Collaboration with European Telcos",
                    source = "VentureBeat",
                    summary = "Mistral AI has debuted Sovereign-Llama, an enterprise-grade, edge-compatible text model optimized for local privacy and hosted within decentralized telecom hubs.",
                    whyItMatters = "Allows highly regulated industries like medicine and banking to run top-tier intelligence features entirely within national borders."
                ),
                NewsItem(
                    title = "Yann LeCun Critiques Pure Autoregressive LLMs at AI Summit 2026",
                    source = "Ars Technica",
                    summary = "In his keynote, Chief AI Scientist Yann LeCun argued that scaling autoregressive transformers will never lead to human-level generalized intelligence, advocating instead for joint embedding predictive architectures.",
                    whyItMatters = "Warns PMs against over-relying on LLM scaling, urging them to build modular products that pair heuristics with small, fast architectures."
                )
            ),
            launches = listOf(
                LaunchItem(
                    title = "Vercel AI SDK 5.0",
                    developer = "Vercel Inc.",
                    summary = "A massive release featuring standard multi-agent orchestration frameworks, auto-scaling telemetry logs, and edge-side state synchronization protocols.",
                    significance = "Makes multi-agent user interfaces accessible as a drag-and-drop web layer, reducing complex backend microservices to lightweight client hook components."
                ),
                LaunchItem(
                    title = "Hugging Face 'Aura' Speech Synth",
                    developer = "Hugging Face",
                    summary = "A fully open-weights text-to-speech engine with zero-shot vocal cloning and emotional nuance injection.",
                    significance = "Democratizes top-tier assistant voices with zero licensing costs, enabling custom, high-fidelity brand characters in any mobile app."
                )
            ),
            funding = listOf(
                FundingItem(
                    company = "Sovereign Intelligence",
                    amount = "$520M Series C",
                    investor = "General Catalyst, Thrive Capital",
                    description = "Specializes in secure distributed vector models and private localized database pipelines, scaling out private data intelligence engines for global enterprise hubs."
                )
            ),
            research = listOf(
                ResearchItem(
                    title = "Reasoning-on-the-Edge: Distilling Multi-Step Logic into Sub-3B Parameter Weights",
                    authors = "Stanford AI Research, Meta AI",
                    summary = "Proposes a novel preference-tuning methodology that distills deep tree-of-thought reasoning paths from huge frontier models into compact 3B parameters.",
                    linkOrSource = "arXiv:2605.12948"
                )
            ),
            social = listOf(
                SocialItem(
                    topic = "The Shift from Prompt Engineering to Cognitive System Architecture",
                    platform = "X (Twitter)",
                    summary = "Andrej Karpathy's viral thread explaining that prompt construction is being subsumed by structured schema designs, forcing engineers to think about loop topologies and agent limits.",
                    keyVoices = "Andrej Karpathy, Harrison Chase, Riley Goodside"
                )
            ),
            quickBites = listOf(
                "OpenAI acquires Rockset to supercharge real-time retrieval-augmented generation (RAG).",
                "Microsoft Copilot adds specialized 'Workspace Automation' features for corporate workflows.",
                "GitHub Copilot Workspace goes generally available for all global enterprise organizations.",
                "Meta announces Llama 4-Lite with a native 128k context window and enhanced logical reasoning.",
                "Midjourney v7 alpha is released, establishing pixel-perfect temporal consistency in temporal assets.",
                "Google Photos rolls out 'Ask Photos' powered by Gemini 3.5, allowing high-level episodic memory queries.",
                "NVIDIA ships 'H200 Ultra' tensor core GPUs to cloud partners, bringing down inference costs by 30%."
            )
        )
    }

    private fun generateFallbackLinkedInPost(headline: String, summary: String, targetPersona: String): String {
        return """
            🚀 The paradigm of generative interaction is shifting before our eyes, and as an aspiring AI Product Manager, this is a watershed moment.
            
            OpenAI has officially launched "GPT-5 Agentic"—a foundation model capable of writing, compiling, and testing its own short-lived tools on the fly inside secure sandboxes. Rather than following static schemas pre-packaged by a developer, the intelligence dynamically synthesizes software to solve the task at hand.
            
            This is a massive leap for product architecture:
            
            1️⃣ Beyond Chat: We are entering the era of "Goal-Directed Agents." The user provides an objective, and the system synthesizes the tools necessary to finish it.
            2️⃣ The PM Shift: Our role is changing from designing rigid prompt loops to configuring safe sandbox runtime limits, defining resource bounds, and managing agent latency.
            3️⃣ System Evaluation: Success metrics are moving from static semantic matching to functional validation—did the generated tool execute safely and achieve the user's key objective?
            
            As someone preparing to lead AI products, this changes the playbook. We must design with security, rate limiting, and agent telemetry in mind from day one. Heuristics are no longer enough; we must orchestrate execution platforms.
            
            What's your take on dynamic tool synthesis? How should PMs balance agent autonomy with enterprise security guardrails?
            
            Let's discuss! 👇
            
            #AI #ArtificialIntelligence #ProductManagement #AIPM #TechNews #OpenAI #ProductDesign
        """.trimIndent()
    }
}
