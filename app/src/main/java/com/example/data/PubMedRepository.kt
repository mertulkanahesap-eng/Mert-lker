package com.example.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory

private const val TAG = "PubMedRepository"

data class RawPubMedPaper(
    val pmid: String,
    val title: String,
    val abstractText: String,
    val journal: String,
    val pubYear: String,
    val authors: String,
    val pubmedUrl: String,
    val scholarUrl: String,
    val sourceDb: String
)

class PubMedRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    /**
     * PubMed E-utilities (esearch + efetch XML) ve yedek olarak Europe PMC REST API üzerinden
     * gerçek, hakemli spor bilimi / fitness makalelerini çeker.
     */
    suspend fun searchPapers(englishQuery: String, limit: Int = 5): List<RawPubMedPaper> =
        withContext(Dispatchers.IO) {
            val fromPubMed = runCatching { fetchFromPubMedEutils(englishQuery, limit) }
                .onFailure { Log.w(TAG, "PubMed E-utilities fetch failed, trying Europe PMC", it) }
                .getOrNull()
                .orEmpty()

            if (fromPubMed.isNotEmpty()) {
                return@withContext fromPubMed
            }

            return@withContext runCatching { fetchFromEuropePmc(englishQuery, limit) }
                .onFailure { Log.e(TAG, "Europe PMC fetch failed", it) }
                .getOrNull()
                .orEmpty()
        }

    private fun fetchFromPubMedEutils(query: String, limit: Int): List<RawPubMedPaper> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val searchUrl =
            "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/esearch.fcgi?db=pubmed&term=$encoded&retmax=$limit&sort=pub+date&retmode=json"
        val searchReq = Request.Builder()
            .url(searchUrl)
            .header("User-Agent", "FitTrackAndroidApp/1.0")
            .build()

        val searchBody = client.newCall(searchReq).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("PubMed HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }

        val idArr = JSONObject(searchBody)
            .optJSONObject("esearchresult")
            ?.optJSONArray("idlist") ?: return emptyList()

        val ids = (0 until idArr.length()).map { idArr.getString(it) }.filter { it.isNotBlank() }
        if (ids.isEmpty()) return emptyList()

        val fetchUrl =
            "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/efetch.fcgi?db=pubmed&id=${ids.joinToString(",")}&retmode=xml"
        val fetchReq = Request.Builder()
            .url(fetchUrl)
            .header("User-Agent", "FitTrackAndroidApp/1.0")
            .build()

        val xmlBody = client.newCall(fetchReq).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("PubMed efetch HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
        if (xmlBody.isBlank()) return emptyList()

        return parsePubMedXml(xmlBody)
    }

    private fun parsePubMedXml(xml: String): List<RawPubMedPaper> {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(xml)))
        val articleNodes = doc.getElementsByTagName("PubmedArticle")
        val results = mutableListOf<RawPubMedPaper>()

        for (i in 0 until articleNodes.length) {
            val node = articleNodes.item(i) as? Element ?: continue
            val pmid = firstTagText(node, "PMID")
            val title = firstTagText(node, "ArticleTitle").trimEnd('.')
            if (pmid.isBlank() || title.isBlank()) continue

            val abstractNodes = node.getElementsByTagName("AbstractText")
            val absBuilder = StringBuilder()
            for (j in 0 until abstractNodes.length) {
                val absEl = abstractNodes.item(j) as? Element ?: continue
                val label = absEl.getAttribute("Label").trim()
                val text = absEl.textContent?.trim().orEmpty()
                if (text.isNotBlank()) {
                    if (absBuilder.isNotEmpty()) absBuilder.append(" ")
                    if (label.isNotBlank()) absBuilder.append("$label: ")
                    absBuilder.append(text)
                }
            }
            val abstractText = absBuilder.toString().trim()

            val journal = firstTagText(node, "ISOAbbreviation")
                .ifBlank { firstTagText(node, "Title") }
                .ifBlank { "PubMed Dergisi" }

            val pubYear = firstTagText(node, "Year")
                .ifBlank { firstTagText(node, "MedlineDate").take(4) }
                .ifBlank { "Güncel" }

            val authorNodes = node.getElementsByTagName("Author")
            val authorNames = mutableListOf<String>()
            for (a in 0 until minOf(3, authorNodes.length)) {
                val aEl = authorNodes.item(a) as? Element ?: continue
                val last = firstTagText(aEl, "LastName")
                val init = firstTagText(aEl, "Initials")
                if (last.isNotBlank()) {
                    authorNames.add(if (init.isNotBlank()) "$last $init" else last)
                }
            }
            val authorsStr = when {
                authorNames.isEmpty() -> "Araştırma Ekibi"
                authorNodes.length > 3 -> "${authorNames.joinToString(", ")} vd."
                else -> authorNames.joinToString(", ")
            }

            val encodedTitle = URLEncoder.encode(title, "UTF-8")
            results.add(
                RawPubMedPaper(
                    pmid = pmid,
                    title = title,
                    abstractText = abstractText,
                    journal = journal,
                    pubYear = pubYear,
                    authors = authorsStr,
                    pubmedUrl = "https://pubmed.ncbi.nlm.nih.gov/$pmid/",
                    scholarUrl = "https://scholar.google.com/scholar?q=$encodedTitle",
                    sourceDb = "PubMed"
                )
            )
        }
        return results
    }

    private fun firstTagText(parent: Element, tagName: String): String {
        val list = parent.getElementsByTagName(tagName)
        if (list.length == 0) return ""
        return list.item(0)?.textContent?.trim().orEmpty()
    }

    private fun fetchFromEuropePmc(query: String, limit: Int): List<RawPubMedPaper> {
        val encoded = URLEncoder.encode("$query AND HAS_ABSTRACT:y", "UTF-8")
        val url =
            "https://www.ebi.ac.uk/europepmc/webservices/rest/search?query=$encoded&resultType=core&pageSize=$limit&format=json&sort=P_PDATE_D%20desc"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "FitTrackAndroidApp/1.0")
            .build()

        val body = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("EuropePMC HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }

        val arr = JSONObject(body)
            .optJSONObject("resultList")
            ?.optJSONArray("result") ?: return emptyList()

        val results = mutableListOf<RawPubMedPaper>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val pmid = o.optString("pmid", "").ifBlank { o.optString("id", "") }
            val title = o.optString("title", "").replace(Regex("<[^>]+>"), "").trim().trimEnd('.')
            if (title.isBlank()) continue
            val abstractText = o.optString("abstractText", "").replace(Regex("<[^>]+>"), "").trim()
            val journal = o.optString("journalTitle", "PubMed / Europe PMC")
            val pubYear = o.optString("pubYear", "Güncel")
            val authors = o.optString("authorString", "Araştırma Ekibi").trimEnd('.')
            val pubmedUrl = if (o.has("pmid") && o.optString("pmid").isNotBlank()) {
                "https://pubmed.ncbi.nlm.nih.gov/${o.optString("pmid")}/"
            } else {
                "https://europepmc.org/article/MED/$pmid"
            }
            val encodedTitle = URLEncoder.encode(title, "UTF-8")
            results.add(
                RawPubMedPaper(
                    pmid = pmid,
                    title = title,
                    abstractText = abstractText,
                    journal = journal,
                    pubYear = pubYear,
                    authors = authors,
                    pubmedUrl = pubmedUrl,
                    scholarUrl = "https://scholar.google.com/scholar?q=$encodedTitle",
                    sourceDb = "PubMed • Europe PMC"
                )
            )
        }
        return results
    }
}
