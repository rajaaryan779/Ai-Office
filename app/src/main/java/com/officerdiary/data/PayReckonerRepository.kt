package com.officerdiary.data

import android.content.Context
import org.json.JSONObject

/**
 * Department-wise pay-fixation ready reckoner data, loaded from the bundled asset
 * `pay_reckoner.json`.
 *
 * Source: Maharashtra Civil Services Revised Pay Rules 2019 — Government Notification,
 * Finance Department, No. RPS 2019/CR-1/SER-9 dated 30 January 2019 (the SCHEDULE of
 * post-wise pay levels + ANNEXURE-II Pay Matrix). Designations are reproduced as printed
 * (English) in the official Schedule; grade pay is the 6th-CPC grade pay and level is the
 * 7th-CPC Pay Matrix level assigned to that post.
 */
data class ReckonerPostEntry(
    val designation: String,   // English designation as printed in the Schedule
    val payBand6th: String,    // 6th CPC pay band, e.g. "9300-34800"
    val gradePay6th: Int,      // 6th CPC grade pay, e.g. 4300
    val level7th: Int,         // 7th CPC pay-matrix level (S-n)
)

data class ReckonerDepartment(
    val name: String,
    val posts: List<ReckonerPostEntry>,
)

object PayReckonerRepository {

    @Volatile
    private var cached: List<ReckonerDepartment>? = null

    /** Authoritative 7th-CPC entry (Index-1) pay per level, from Annexure-II. */
    @Volatile
    private var entryByLevel: Map<Int, Int> = emptyMap()

    const val SOURCE_MR =
        "स्रोत: महाराष्ट्र नागरी सेवा (सुधारित वेतन) नियम, २०१९ — शासन अधिसूचना, वित्त विभाग, " +
        "क्र. RPS 2019/CR-1/SER-9, दि. ३०.०१.२०१९ (अनुसूची: पदनिहाय वेतनस्तर + परिशिष्ट-II वेतन मॅट्रिक्स)."

    fun load(context: Context): List<ReckonerDepartment> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val json = context.assets.open("pay_reckoner.json").bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val root = JSONObject(json)
            root.optJSONObject("entryPay")?.let { ep ->
                val map = HashMap<Int, Int>()
                val keys = ep.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k.toInt()] = ep.getInt(k)
                }
                entryByLevel = map
            }
            val deptArr = root.getJSONArray("departments")
            val list = buildList {
                for (i in 0 until deptArr.length()) {
                    val d = deptArr.getJSONObject(i)
                    val postsArr = d.getJSONArray("posts")
                    val posts = buildList {
                        for (j in 0 until postsArr.length()) {
                            val p = postsArr.getJSONArray(j)   // [designation, band, gp, level]
                            add(
                                ReckonerPostEntry(
                                    designation = p.getString(0),
                                    payBand6th = p.getString(1),
                                    gradePay6th = p.getInt(2),
                                    level7th = p.getInt(3),
                                )
                            )
                        }
                    }
                    add(ReckonerDepartment(name = d.getString("name"), posts = posts))
                }
            }
            cached = list
            return list
        }
    }

    /** 7th-CPC entry pay for a level (from the notified Annexure-II). */
    fun entryPay(level: Int): Int = entryByLevel[level] ?: 0

    fun departments(context: Context): List<ReckonerDepartment> = load(context)

    /** Case-insensitive department name filter. */
    fun filterDepartments(context: Context, query: String): List<ReckonerDepartment> {
        val all = load(context)
        if (query.isBlank()) return all
        val q = query.trim().lowercase()
        return all.filter { it.name.lowercase().contains(q) }
    }

    /** Total post count across all departments (for display). */
    fun totalPosts(context: Context): Int = load(context).sumOf { it.posts.size }
}
