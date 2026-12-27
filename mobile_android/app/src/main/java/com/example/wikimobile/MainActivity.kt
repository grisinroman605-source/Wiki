package com.example.wikimobile

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    // Android Emulator maps 10.0.2.2 to the host computer running Django.
    private val apiBase = "http://10.0.2.2:8000/"
    private val executor = Executors.newSingleThreadExecutor()

    private lateinit var articleList: LinearLayout
    private lateinit var categoryList: LinearLayout
    private lateinit var searchField: EditText
    private lateinit var progress: ProgressBar
    private lateinit var emptyMessage: TextView
    private lateinit var articleCount: TextView
    private lateinit var refreshControl: TextView

    private var articles: List<WikiArticle> = emptyList()
    private var tags: List<WikiTag> = emptyList()
    private var selectedTagSlug: String? = null
    private var currentQuery = ""
    private var showingArticle = false
    private var pendingQuery = ""

    private val localNetworkPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                loadArticles(pendingQuery)
            } else {
                showListMessage("Чтобы загружать статьи с компьютера, разреши Atlas Wiki доступ к локальной сети в настройках Android.")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = NAVY
        window.navigationBarColor = NAVY
        renderHome()
        requestNetworkAccessAndLoad()
    }

    private fun requestNetworkAccessAndLoad(query: String = currentQuery) {
        pendingQuery = query
        if (Build.VERSION.SDK_INT >= 37 &&
            checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
        ) {
            localNetworkPermissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        } else {
            loadArticles(query)
        }
    }

    // -------------------------------------------------------------------------
    // Library screen
    // -------------------------------------------------------------------------

    private fun renderHome() {
        showingArticle = false
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(PAGE)
        }
        root.addView(buildHeader())

        val scroll = ScrollView(this).apply {
            clipToPadding = false
            isFillViewport = true
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
        }

        content.addView(buildHero())
        content.addView(space(22))
        content.addView(sectionTitle("Категории", "Выбери тему, чтобы отфильтровать материалы"))

        val categoryScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
        }
        categoryList = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(12), dp(4), dp(4))
        }
        categoryScroll.addView(categoryList)
        content.addView(categoryScroll)

        content.addView(space(18))
        val headingRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val headings = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        headings.addView(text("Последние публикации", 22f, INK, true))
        headings.addView(text("Материалы сообщества Atlas Wiki", 12f, MUTED))
        headingRow.addView(headings, LinearLayout.LayoutParams(0, -2, 1f))
        articleCount = text("Загрузка…", 11f, BLUE, true).apply {
            setPadding(dp(10), dp(7), dp(10), dp(7))
            background = rounded(WHITE, 18f, BORDER, 1)
        }
        headingRow.addView(articleCount)
        content.addView(headingRow)
        content.addView(space(14))

        progress = ProgressBar(this).apply { visibility = View.GONE }
        val progressRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(progress, LinearLayout.LayoutParams(dp(28), dp(28)))
        }
        content.addView(progressRow)

        articleList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        emptyMessage = text("Загружаем библиотеку…", 13f, MUTED).apply {
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(36), dp(12), dp(36))
        }
        articleList.addView(emptyMessage)
        content.addView(articleList)

        content.addView(space(12))
        content.addView(text("ATLAS WIKI  ·  БАЗА ЗНАНИЙ", 10f, MUTED, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(8))
        })

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        if (tags.isNotEmpty()) renderCategories()
        if (articles.isNotEmpty()) renderArticleCards()
    }

    private fun buildHeader(): View {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
            setBackgroundColor(WHITE)
            elevation = dp(3).toFloat()
        }
        val logo = TextView(this).apply {
            text = "A"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = rounded(NAVY, 13f)
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(42), dp(42)))
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        brand.addView(text("ATLAS WIKI", 14f, INK, true))
        brand.addView(text("ПРОСТРАНСТВО ЗНАНИЙ", 9f, MUTED, true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        refreshControl = TextView(this).apply {
            text = "Обновить  ↻"
            textSize = 12f
            setTextColor(BLUE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(BLUE_SOFT, 12f)
            setOnClickListener { requestNetworkAccessAndLoad(searchField.text.toString()) }
        }
        header.addView(refreshControl)
        return header
    }

    private fun buildHero(): View {
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(20))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(NAVY, Color.rgb(32, 69, 112))
            ).apply { cornerRadius = dp(24).toFloat() }
            elevation = dp(4).toFloat()
        }
        val eyebrow = TextView(this).apply {
            text = "●  ЦЕНТР ЗНАНИЙ"
            textSize = 10f
            letterSpacing = 0.12f
            setTextColor(Color.rgb(132, 226, 211))
            typeface = Typeface.DEFAULT_BOLD
        }
        hero.addView(eyebrow)
        hero.addView(space(14))
        hero.addView(text("Знания, которые\nдвигают вперёд.", 27f, WHITE, true))
        hero.addView(space(9))
        hero.addView(text(
            "Открывай полезные материалы, изучай опыт сообщества и собирай свою базу знаний.",
            13f, Color.rgb(211, 222, 239)
        ))
        hero.addView(space(18))

        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(5), dp(5), dp(5))
            background = rounded(WHITE, 14f)
        }
        searchField = EditText(this).apply {
            hint = "Поиск статей и тем…"
            textSize = 14f
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setTextColor(INK)
            setHintTextColor(MUTED)
            setPadding(dp(7), dp(8), dp(7), dp(8))
            background = rounded(Color.TRANSPARENT, 0f)
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    requestNetworkAccessAndLoad(searchField.text.toString())
                    true
                } else false
            }
        }
        searchRow.addView(searchField, LinearLayout.LayoutParams(0, dp(46), 1f))
        val searchButton = TextView(this).apply {
            text = "Найти"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(16), 0, dp(16), 0)
            background = rounded(BLUE, 11f)
            setOnClickListener { requestNetworkAccessAndLoad(searchField.text.toString()) }
        }
        searchRow.addView(searchButton, LinearLayout.LayoutParams(-2, dp(42)))
        hero.addView(searchRow)
        hero.addView(space(10))
        hero.addView(text("Поиск по проверенным публикациям сообщества", 10f, Color.rgb(200, 214, 233)))
        return hero
    }

    private fun sectionTitle(title: String, subtitle: String): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(text(title, 19f, INK, true))
        box.addView(space(3))
        box.addView(text(subtitle, 11f, MUTED))
        return box
    }

    private fun renderCategories() {
        if (!::categoryList.isInitialized) return
        categoryList.removeAllViews()
        categoryList.addView(categoryChip("Все материалы", null))
        tags.forEach { tag -> categoryList.addView(categoryChip(tag.name, tag.slug)) }
        if (articles.any { it.tags.isEmpty() }) {
            categoryList.addView(categoryChip("Без категории", UNCATEGORIZED))
        }
    }

    private fun categoryChip(label: String, slug: String?): View {
        val selected = selectedTagSlug == slug
        return TextView(this).apply {
            text = label
            textSize = 12f
            typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            setTextColor(if (selected) WHITE else NAVY)
            setPadding(dp(15), dp(10), dp(15), dp(10))
            background = rounded(if (selected) NAVY else WHITE, 22f, if (selected) NAVY else BORDER, 1)
            val params = LinearLayout.LayoutParams(-2, -2)
            params.marginEnd = dp(8)
            layoutParams = params
            setOnClickListener {
                selectedTagSlug = slug
                renderCategories()
                renderArticleCards()
            }
        }
    }

    private fun renderArticleCards() {
        if (!::articleList.isInitialized) return
        articleList.removeAllViews()
        val filtered = when (selectedTagSlug) {
            null -> articles
            UNCATEGORIZED -> articles.filter { it.tags.isEmpty() }
            else -> articles.filter { article -> article.tags.any { it.slug == selectedTagSlug } }
        }
        articleCount.text = "${filtered.size} ${pluralArticles(filtered.size)}"

        if (filtered.isEmpty()) {
            emptyMessage.text = if (articles.isEmpty()) {
                "Пока нет опубликованных статей. Попробуй обновить список позже."
            } else {
                "В этой категории пока нет материалов. Выбери другую тему."
            }
            articleList.addView(emptyMessage)
            return
        }

        filtered.forEachIndexed { index, article ->
            articleList.addView(articleCard(article, index + 1))
        }
    }

    private fun articleCard(article: WikiArticle, index: Int): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(16), dp(17), dp(16))
            background = rounded(WHITE, 18f, BORDER, 1)
            elevation = dp(2).toFloat()
            isClickable = true
            isFocusable = true
            setOnClickListener { openArticle(article.id) }
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(text("МАТЕРИАЛ  ·  ${index.toString().padStart(2, '0')}", 9f, BLUE, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        val approved = TextView(this).apply {
            text = "ПРОВЕРЕНО"
            textSize = 8f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(GREEN)
            setPadding(dp(8), dp(5), dp(8), dp(5))
            background = rounded(GREEN_SOFT, 12f)
        }
        top.addView(approved)
        card.addView(top)
        card.addView(space(10))
        card.addView(text(article.title, 19f, INK, true))
        card.addView(space(6))
        val excerpt = article.content.trim().replace(Regex("\\s+"), " ")
        card.addView(text(if (excerpt.length > 180) excerpt.take(180).trimEnd() + "…" else excerpt,
            13f, MUTED))

        if (article.tags.isNotEmpty()) {
            card.addView(space(12))
            val tagRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            article.tags.take(3).forEach { tag ->
                val tagView = TextView(this).apply {
                    text = tag.name
                    textSize = 10f
                    setTextColor(BLUE)
                    setPadding(dp(9), dp(5), dp(9), dp(5))
                    background = rounded(BLUE_SOFT, 10f)
                    val p = LinearLayout.LayoutParams(-2, -2)
                    p.marginEnd = dp(6)
                    layoutParams = p
                }
                tagRow.addView(tagView)
            }
            card.addView(tagRow)
        }

        card.addView(space(13))
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val meta = "${article.authorName}  ·  ${article.viewsCount} просмотров"
        footer.addView(text(meta, 10f, MUTED), LinearLayout.LayoutParams(0, -2, 1f))
        footer.addView(text("Читать полностью  →", 11f, BLUE, true))
        card.addView(footer)

        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = dp(12)
        card.layoutParams = params
        return card
    }

    // -------------------------------------------------------------------------
    // Article detail screen
    // -------------------------------------------------------------------------

    private fun openArticle(articleId: Int) {
        showingArticle = true
        renderDetailLoading()
        executor.execute {
            try {
                val article = parseArticle(JSONObject(getJson("api/articles/$articleId/")))
                val comments = try {
                    parseList(getJson("api/comments/?article=$articleId")).map { parseComment(it) }
                } catch (_: Exception) {
                    emptyList()
                }
                runOnUiThread { renderArticleDetail(article, comments) }
            } catch (error: Exception) {
                runOnUiThread {
                    renderDetailError("Не удалось открыть статью.\n${error.localizedMessage}")
                }
            }
        }
    }

    private fun renderDetailLoading() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(PAGE)
        }
        root.addView(detailHeader())
        val loading = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.VERTICAL
        }
        val spinner = ProgressBar(this)
        loading.addView(spinner, LinearLayout.LayoutParams(dp(42), dp(42)))
        loading.addView(space(12))
        loading.addView(text("Загружаем статью…", 13f, MUTED))
        root.addView(loading, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun detailHeader(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(14))
            setBackgroundColor(WHITE)
        }
        val back = TextView(this).apply {
            text = "‹  Библиотека"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(BLUE)
            setPadding(0, dp(8), dp(12), dp(8))
            setOnClickListener { renderHome() }
        }
        bar.addView(back, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(text("ATLAS WIKI", 11f, INK, true))
        return bar
    }

    private fun renderArticleDetail(article: WikiArticle, comments: List<WikiComment>) {
        showingArticle = true
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(PAGE)
        }
        root.addView(detailHeader())

        val scroll = ScrollView(this).apply { clipToPadding = false }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
        }

        val articlePanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(21), dp(20), dp(22))
            background = rounded(WHITE, 20f, BORDER, 1)
            elevation = dp(2).toFloat()
        }

        articlePanel.addView(text("ПУБЛИКАЦИЯ  ·  ${article.authorName}", 10f, BLUE, true))
        articlePanel.addView(space(12))
        articlePanel.addView(text(article.title, 26f, INK, true))
        articlePanel.addView(space(12))

        val metadata = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        metadata.addView(text("${formatDate(article.createdAt)}  ·  ${article.viewsCount} просмотров", 11f, MUTED))
        articlePanel.addView(metadata)

        if (article.tags.isNotEmpty()) {
            articlePanel.addView(space(14))
            val tagRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            article.tags.forEach { tag ->
                val tagView = TextView(this).apply {
                    text = tag.name
                    textSize = 10f
                    setTextColor(BLUE)
                    setPadding(dp(9), dp(6), dp(9), dp(6))
                    background = rounded(BLUE_SOFT, 10f)
                    val p = LinearLayout.LayoutParams(-2, -2)
                    p.marginEnd = dp(7)
                    layoutParams = p
                }
                tagRow.addView(tagView)
            }
            articlePanel.addView(tagRow)
        }

        articlePanel.addView(space(20))
        val body = text(article.content, 15f, Color.rgb(55, 68, 87))
        body.setLineSpacing(dp(5).toFloat(), 1.08f)
        articlePanel.addView(body)
        articlePanel.addView(space(18))

        val stats = TextView(this).apply {
            text = "♡ ${article.likesCount} лайков     ◷ ${article.viewsCount} просмотров     ▤ ${comments.size} комментариев"
            textSize = 11f
            setTextColor(MUTED)
            setPadding(0, dp(12), 0, 0)
        }
        articlePanel.addView(stats)
        content.addView(articlePanel)

        content.addView(space(22))
        content.addView(text("Обсуждение", 20f, INK, true))
        content.addView(space(10))
        if (comments.isEmpty()) {
            val noComments = TextView(this).apply {
                text = "Пока нет комментариев к этой статье."
                textSize = 13f
                setTextColor(MUTED)
                setPadding(dp(15), dp(16), dp(15), dp(16))
                background = rounded(WHITE, 14f, BORDER, 1)
            }
            content.addView(noComments)
        } else {
            comments.forEach { comment ->
                val commentCard = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(15), dp(13), dp(15), dp(13))
                    background = rounded(WHITE, 14f, BORDER, 1)
                }
                commentCard.addView(text(comment.authorName, 12f, INK, true))
                commentCard.addView(space(6))
                commentCard.addView(text(comment.text, 13f, MUTED))
                val p = LinearLayout.LayoutParams(-1, -2)
                p.bottomMargin = dp(9)
                content.addView(commentCard, p)
            }
        }

        content.addView(space(16))
        val backButton = Button(this).apply {
            text = "← Вернуться к библиотеке"
            setTextColor(WHITE)
            background = rounded(NAVY, 13f)
            setOnClickListener { renderHome() }
        }
        content.addView(backButton, LinearLayout.LayoutParams(-1, dp(48)))

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun renderDetailError(message: String) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(PAGE)
        }
        root.addView(detailHeader())
        val error = TextView(this).apply {
            text = message
            textSize = 13f
            setTextColor(MUTED)
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        root.addView(error, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    override fun onBackPressed() {
        if (showingArticle) {
            renderHome()
        } else {
            super.onBackPressed()
        }
    }

    // -------------------------------------------------------------------------
    // API and model parsing
    // -------------------------------------------------------------------------

    private fun loadArticles(query: String = "") {
        currentQuery = query
        selectedTagSlug = null
        if (::progress.isInitialized) progress.visibility = View.VISIBLE
        if (::articleList.isInitialized) {
            articleList.removeAllViews()
            emptyMessage.text = "Загружаем публикации…"
            articleList.addView(emptyMessage)
        }
        if (::refreshControl.isInitialized) refreshControl.isEnabled = false

        executor.execute {
            try {
                val suffix = if (query.isBlank()) {
                    "api/articles/"
                } else {
                    "api/articles/?search=${URLEncoder.encode(query, "UTF-8")}"
                }
                val loadedArticles = parseList(getJson(suffix)).map { parseArticle(it) }
                val loadedTags = try {
                    parseList(getJson("api/tags/")).map { parseTag(it) }
                } catch (_: Exception) {
                    emptyList()
                }

                runOnUiThread {
                    articles = loadedArticles
                    tags = loadedTags
                    if (!showingArticle) {
                        renderCategories()
                        renderArticleCards()
                    }
                    progress.visibility = View.GONE
                    if (::refreshControl.isInitialized) refreshControl.isEnabled = true
                }
            } catch (error: Exception) {
                runOnUiThread {
                    if (!showingArticle) {
                        showListMessage(
                            "Не удалось загрузить статьи.\n\n" +
                                "${error.localizedMessage}\n\n" +
                                "Проверь, что Django запущен и доступ к локальной сети разрешён."
                        )
                    }
                    if (::progress.isInitialized) progress.visibility = View.GONE
                    if (::refreshControl.isInitialized) refreshControl.isEnabled = true
                }
            }
        }
    }

    private fun showListMessage(message: String) {
        if (!::articleList.isInitialized || !::emptyMessage.isInitialized) return
        articleList.removeAllViews()
        emptyMessage.text = message
        articleList.addView(emptyMessage)
        if (::progress.isInitialized) progress.visibility = View.GONE
        if (::refreshControl.isInitialized) refreshControl.isEnabled = true
    }

    private fun getJson(path: String): String {
        val connection = (URL(apiBase + path).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            useCaches = false
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("HTTP $code: $body")
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun parseList(body: String): List<JSONObject> {
        val trimmed = body.trim()
        val array = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).optJSONArray("results") ?: JSONArray()
        }
        return (0 until array.length()).map { array.getJSONObject(it) }
    }

    private fun parseArticle(json: JSONObject): WikiArticle {
        val tagArray = json.optJSONArray("tags") ?: JSONArray()
        val parsedTags = (0 until tagArray.length()).mapNotNull { index ->
            runCatching { parseTag(tagArray.getJSONObject(index)) }.getOrNull()
        }
        return WikiArticle(
            id = json.optInt("id"),
            title = json.optString("title", "Без названия"),
            content = json.optString("content", ""),
            authorName = json.optString("author_name", "Автор"),
            tags = parsedTags,
            createdAt = json.optString("created_at", ""),
            viewsCount = json.optInt("views_count", 0),
            commentsCount = json.optInt("comments_count", 0),
            likesCount = json.optInt("likes_count", 0)
        )
    }

    private fun parseTag(json: JSONObject): WikiTag = WikiTag(
        id = json.optInt("id"),
        name = json.optString("name", "Тема"),
        slug = json.optString("slug", "")
    )

    private fun parseComment(json: JSONObject): WikiComment = WikiComment(
        authorName = json.optString("author_name", "Пользователь"),
        text = json.optString("text", "")
    )

    private fun formatDate(value: String): String {
        if (value.isBlank()) return "Дата не указана"
        return value.substringBefore('T')
    }

    private fun pluralArticles(count: Int): String = when {
        count % 10 == 1 && count % 100 != 11 -> "статья"
        count % 10 in 2..4 && count % 100 !in 12..14 -> "статьи"
        else -> "статей"
    }

    // -------------------------------------------------------------------------
    // Small UI helpers
    // -------------------------------------------------------------------------

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun space(heightDp: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(-1, dp(heightDp))
    }

    private fun rounded(
        color: Int,
        radiusDp: Float,
        strokeColor: Int = Color.TRANSPARENT,
        strokeDp: Int = 0
    ): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp.toInt()).toFloat()
        if (strokeDp > 0) setStroke(dp(strokeDp), strokeColor)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private data class WikiTag(
        val id: Int,
        val name: String,
        val slug: String
    )

    private data class WikiArticle(
        val id: Int,
        val title: String,
        val content: String,
        val authorName: String,
        val tags: List<WikiTag>,
        val createdAt: String,
        val viewsCount: Int,
        val commentsCount: Int,
        val likesCount: Int
    )

    private data class WikiComment(
        val authorName: String,
        val text: String
    )

    companion object {
        private val NAVY = Color.rgb(17, 29, 49)
        private val PAGE = Color.rgb(246, 248, 251)
        private val WHITE = Color.WHITE
        private val INK = Color.rgb(23, 36, 58)
        private val MUTED = Color.rgb(111, 126, 148)
        private val BLUE = Color.rgb(43, 101, 211)
        private val BLUE_SOFT = Color.rgb(235, 242, 255)
        private val BORDER = Color.rgb(229, 235, 243)
        private val GREEN = Color.rgb(28, 132, 98)
        private val GREEN_SOFT = Color.rgb(229, 246, 239)
        private const val UNCATEGORIZED = "__uncategorized__"
    }
}
