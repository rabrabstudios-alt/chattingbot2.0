package com.example.data

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.util.Locale

sealed interface SvgShapeElement {
    val fillHex: String?
    val strokeHex: String?
    val strokeWidth: Float
    val opacity: Float

    data class RectShape(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val rx: Float = 0f,
        override val fillHex: String? = null,
        override val strokeHex: String? = null,
        override val strokeWidth: Float = 1f,
        override val opacity: Float = 1f,
    ) : SvgShapeElement

    data class CircleShape(
        val cx: Float,
        val cy: Float,
        val r: Float,
        override val fillHex: String? = null,
        override val strokeHex: String? = null,
        override val strokeWidth: Float = 1f,
        override val opacity: Float = 1f,
    ) : SvgShapeElement

    data class EllipseShape(
        val cx: Float,
        val cy: Float,
        val rx: Float,
        val ry: Float,
        override val fillHex: String? = null,
        override val strokeHex: String? = null,
        override val strokeWidth: Float = 1f,
        override val opacity: Float = 1f,
    ) : SvgShapeElement

    data class LineShape(
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        override val fillHex: String? = null,
        override val strokeHex: String? = "#0F242B",
        override val strokeWidth: Float = 2f,
        override val opacity: Float = 1f,
    ) : SvgShapeElement

    data class PolygonShape(
        val points: List<Pair<Float, Float>>,
        val closed: Boolean = true,
        override val fillHex: String? = null,
        override val strokeHex: String? = null,
        override val strokeWidth: Float = 1f,
        override val opacity: Float = 1f,
    ) : SvgShapeElement

    data class PathShape(
        val pathData: String,
        override val fillHex: String? = null,
        override val strokeHex: String? = null,
        override val strokeWidth: Float = 2f,
        override val opacity: Float = 1f,
    ) : SvgShapeElement

    data class TextShape(
        val x: Float,
        val y: Float,
        val text: String,
        val fontSize: Float = 24f,
        val anchor: String = "start",
        override val fillHex: String? = "#0F242B",
        override val strokeHex: String? = null,
        override val strokeWidth: Float = 0f,
        override val opacity: Float = 1f,
    ) : SvgShapeElement
}

data class EditableSvgLayer(
    val id: String,
    val name: String,
    val visible: Boolean = true,
    val opacity: Float = 1f,
    val tintOverrideHex: String? = null,
    val shapes: List<SvgShapeElement>,
)

data class SvgLayerDocument(
    val viewBoxWidth: Float = 400f,
    val viewBoxHeight: Float = 400f,
    val layers: List<EditableSvgLayer>,
)

object SvgLayerEngine {

    fun extractSvgBlock(rawModelOutput: String): String {
        val cleaned = rawModelOutput
            .replace("```svg", "")
            .replace("```xml", "")
            .replace("```", "")
            .trim()
        val start = cleaned.indexOf("<svg", ignoreCase = true)
        val end = cleaned.lastIndexOf("</svg>", ignoreCase = true)
        if (start >= 0 && end > start) {
            return cleaned.substring(start, end + 6).trim()
        }
        return cleaned
    }

    fun parseSvg(rawSvg: String): SvgLayerDocument {
        val svg = extractSvgBlock(rawSvg)
        require(svg.contains("<svg", ignoreCase = true)) {
            "Response did not contain valid SVG XML."
        }
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser().apply { setInput(StringReader(svg)) }

        var viewW = 400f
        var viewH = 400f
        val layers = mutableListOf<EditableSvgLayer>()
        var currentLayerId: String? = null
        var currentLayerName: String? = null
        var currentLayerVisible = true
        var currentLayerOpacity = 1f
        var currentShapes = mutableListOf<SvgShapeElement>()
        val ungroupedShapes = mutableListOf<SvgShapeElement>()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.substringAfter(':').lowercase(Locale.US)
                    when (tag) {
                        "svg" -> {
                            val vb = parser.getAttributeValue(null, "viewBox")
                                ?.trim()
                                ?.split(Regex("[\\s,]+"))
                                ?.mapNotNull { it.toFloatOrNull() }
                            if (vb != null && vb.size >= 4) {
                                viewW = vb[2].coerceAtLeast(32f)
                                viewH = vb[3].coerceAtLeast(32f)
                            } else {
                                viewW = parseNum(parser.getAttributeValue(null, "width"), 400f)
                                viewH = parseNum(parser.getAttributeValue(null, "height"), 400f)
                            }
                        }
                        "g" -> {
                            val rawId = parser.getAttributeValue(null, "id")
                                ?: "layer_${layers.size + 1}"
                            val label = parser.getAttributeValue(null, "data-layer")
                                ?: parser.getAttributeValue(null, "inkscape:label")
                                ?: rawId.replace('_', ' ').replace('-', ' ')
                                    .replaceFirstChar { it.uppercase() }
                            val displayAttr = parser.getAttributeValue(null, "display")
                            currentLayerId = rawId
                            currentLayerName = label
                            currentLayerVisible = displayAttr?.equals("none", ignoreCase = true) != true
                            currentLayerOpacity = parseNum(parser.getAttributeValue(null, "opacity"), 1f)
                                .coerceIn(0.05f, 1f)
                            currentShapes = mutableListOf()
                        }
                        else -> {
                            val shape = parseShapeElement(tag, parser)
                            if (shape != null) {
                                if (currentLayerId != null) {
                                    currentShapes.add(shape)
                                } else {
                                    ungroupedShapes.add(shape)
                                }
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.substringAfter(':').lowercase(Locale.US)
                    if (tag == "g" && currentLayerId != null) {
                        if (currentShapes.isNotEmpty()) {
                            layers.add(
                                EditableSvgLayer(
                                    id = currentLayerId!!,
                                    name = currentLayerName ?: currentLayerId!!,
                                    visible = currentLayerVisible,
                                    opacity = currentLayerOpacity,
                                    shapes = currentShapes.toList(),
                                )
                            )
                        }
                        currentLayerId = null
                        currentLayerName = null
                        currentShapes = mutableListOf()
                    }
                }
            }
            event = parser.next()
        }

        if (ungroupedShapes.isNotEmpty()) {
            layers.add(
                0,
                EditableSvgLayer(
                    id = "base_layer",
                    name = "Base Layer",
                    visible = true,
                    opacity = 1f,
                    shapes = ungroupedShapes,
                ),
            )
        }

        require(layers.isNotEmpty()) { "No editable SVG layers or shapes were found." }
        return SvgLayerDocument(
            viewBoxWidth = viewW,
            viewBoxHeight = viewH,
            layers = layers,
        )
    }

    fun serializeSvg(doc: SvgLayerDocument): String = buildString {
        appendLine("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${fmt(doc.viewBoxWidth)} ${fmt(doc.viewBoxHeight)}">""")
        doc.layers.forEach { layer ->
            val displayAttr = if (layer.visible) "" else """ display="none""""
            val opacityAttr = if (layer.opacity < 0.99f) """ opacity="${fmt(layer.opacity)}"""" else ""
            appendLine("""  <g id="${esc(layer.id)}" data-layer="${esc(layer.name)}"$displayAttr$opacityAttr>""")
            layer.shapes.forEach { shape ->
                val effectiveFill = layer.tintOverrideHex ?: shape.fillHex
                val stroke = shape.strokeHex
                val styleAttrs = buildString {
                    if (!effectiveFill.isNullOrBlank()) append(""" fill="${esc(effectiveFill)}"""")
                    else append(""" fill="none"""")
                    if (!stroke.isNullOrBlank()) {
                        append(""" stroke="${esc(stroke)}" stroke-width="${fmt(shape.strokeWidth)}"""")
                    }
                    if (shape.opacity < 0.99f) append(""" opacity="${fmt(shape.opacity)}"""")
                }
                when (shape) {
                    is SvgShapeElement.RectShape -> appendLine(
                        """    <rect x="${fmt(shape.x)}" y="${fmt(shape.y)}" width="${fmt(shape.width)}" height="${fmt(shape.height)}" rx="${fmt(shape.rx)}"$styleAttrs />"""
                    )
                    is SvgShapeElement.CircleShape -> appendLine(
                        """    <circle cx="${fmt(shape.cx)}" cy="${fmt(shape.cy)}" r="${fmt(shape.r)}"$styleAttrs />"""
                    )
                    is SvgShapeElement.EllipseShape -> appendLine(
                        """    <ellipse cx="${fmt(shape.cx)}" cy="${fmt(shape.cy)}" rx="${fmt(shape.rx)}" ry="${fmt(shape.ry)}"$styleAttrs />"""
                    )
                    is SvgShapeElement.LineShape -> appendLine(
                        """    <line x1="${fmt(shape.x1)}" y1="${fmt(shape.y1)}" x2="${fmt(shape.x2)}" y2="${fmt(shape.y2)}"$styleAttrs />"""
                    )
                    is SvgShapeElement.PolygonShape -> {
                        val pts = shape.points.joinToString(" ") { "${fmt(it.first)},${fmt(it.second)}" }
                        val tag = if (shape.closed) "polygon" else "polyline"
                        appendLine("""    <$tag points="$pts"$styleAttrs />""")
                    }
                    is SvgShapeElement.PathShape -> appendLine(
                        """    <path d="${esc(shape.pathData)}"$styleAttrs />"""
                    )
                    is SvgShapeElement.TextShape -> appendLine(
                        """    <text x="${fmt(shape.x)}" y="${fmt(shape.y)}" font-size="${fmt(shape.fontSize)}" text-anchor="${esc(shape.anchor)}"$styleAttrs>${esc(shape.text)}</text>"""
                    )
                }
            }
            appendLine("  </g>")
        }
        append("</svg>")
    }

    private fun parseShapeElement(tag: String, parser: XmlPullParser): SvgShapeElement? {
        val fill = normalizeColor(parser.getAttributeValue(null, "fill"))
        val stroke = normalizeColor(parser.getAttributeValue(null, "stroke"))
        val strokeW = parseNum(parser.getAttributeValue(null, "stroke-width"), 2f)
        val opacity = parseNum(parser.getAttributeValue(null, "opacity"), 1f).coerceIn(0f, 1f)

        return when (tag) {
            "rect" -> SvgShapeElement.RectShape(
                x = parseNum(parser.getAttributeValue(null, "x"), 0f),
                y = parseNum(parser.getAttributeValue(null, "y"), 0f),
                width = parseNum(parser.getAttributeValue(null, "width"), 100f),
                height = parseNum(parser.getAttributeValue(null, "height"), 100f),
                rx = parseNum(parser.getAttributeValue(null, "rx"), 0f),
                fillHex = fill ?: "#0FA968",
                strokeHex = stroke,
                strokeWidth = strokeW,
                opacity = opacity,
            )
            "circle" -> SvgShapeElement.CircleShape(
                cx = parseNum(parser.getAttributeValue(null, "cx"), 50f),
                cy = parseNum(parser.getAttributeValue(null, "cy"), 50f),
                r = parseNum(parser.getAttributeValue(null, "r"), 25f),
                fillHex = fill ?: "#0EA5E9",
                strokeHex = stroke,
                strokeWidth = strokeW,
                opacity = opacity,
            )
            "ellipse" -> SvgShapeElement.EllipseShape(
                cx = parseNum(parser.getAttributeValue(null, "cx"), 50f),
                cy = parseNum(parser.getAttributeValue(null, "cy"), 50f),
                rx = parseNum(parser.getAttributeValue(null, "rx"), 40f),
                ry = parseNum(parser.getAttributeValue(null, "ry"), 25f),
                fillHex = fill ?: "#14B8A6",
                strokeHex = stroke,
                strokeWidth = strokeW,
                opacity = opacity,
            )
            "line" -> SvgShapeElement.LineShape(
                x1 = parseNum(parser.getAttributeValue(null, "x1"), 0f),
                y1 = parseNum(parser.getAttributeValue(null, "y1"), 0f),
                x2 = parseNum(parser.getAttributeValue(null, "x2"), 100f),
                y2 = parseNum(parser.getAttributeValue(null, "y2"), 100f),
                fillHex = null,
                strokeHex = stroke ?: fill ?: "#0F242B",
                strokeWidth = strokeW,
                opacity = opacity,
            )
            "polygon", "polyline" -> {
                val ptsRaw = parser.getAttributeValue(null, "points").orEmpty().trim()
                val nums = ptsRaw.split(Regex("[\\s,]+")).mapNotNull { it.toFloatOrNull() }
                val pts = buildList {
                    var i = 0
                    while (i + 1 < nums.size) {
                        add(nums[i] to nums[i + 1])
                        i += 2
                    }
                }
                if (pts.isEmpty()) null else SvgShapeElement.PolygonShape(
                    points = pts,
                    closed = tag == "polygon",
                    fillHex = if (tag == "polygon") (fill ?: "#0FA968") else null,
                    strokeHex = stroke ?: if (tag == "polyline") "#0EA5E9" else null,
                    strokeWidth = strokeW,
                    opacity = opacity,
                )
            }
            "path" -> {
                val d = parser.getAttributeValue(null, "d").orEmpty().trim()
                if (d.isBlank()) null else SvgShapeElement.PathShape(
                    pathData = d,
                    fillHex = fill,
                    strokeHex = stroke ?: if (fill == null) "#0F242B" else null,
                    strokeWidth = strokeW,
                    opacity = opacity,
                )
            }
            "text" -> {
                val x = parseNum(parser.getAttributeValue(null, "x"), 40f)
                val y = parseNum(parser.getAttributeValue(null, "y"), 40f)
                val fontSize = parseNum(parser.getAttributeValue(null, "font-size"), 22f)
                val anchor = parser.getAttributeValue(null, "text-anchor") ?: "start"
                val content = parser.nextText().trim()
                if (content.isBlank()) null else SvgShapeElement.TextShape(
                    x = x,
                    y = y,
                    text = content,
                    fontSize = fontSize,
                    anchor = anchor,
                    fillHex = fill ?: "#0F242B",
                    strokeHex = stroke,
                    strokeWidth = strokeW,
                    opacity = opacity,
                )
            }
            else -> null
        }
    }

    private fun parseNum(raw: String?, defaultVal: Float): Float =
        raw?.trim()?.removeSuffix("px")?.removeSuffix("pt")?.toFloatOrNull() ?: defaultVal

    private fun normalizeColor(raw: String?): String? {
        val clean = raw?.trim()?.takeIf { it.isNotBlank() && !it.equals("none", ignoreCase = true) }
            ?: return null
        if (clean.startsWith("#")) return clean
        return NAMED_COLORS[clean.lowercase(Locale.US)] ?: clean
    }

    private fun fmt(value: Float): String =
        if (value % 1f == 0f) value.toInt().toString() else String.format(Locale.US, "%.1f", value)

    private fun esc(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private val NAMED_COLORS = mapOf(
        "white" to "#FFFFFF",
        "black" to "#000000",
        "red" to "#EF4444",
        "green" to "#10B981",
        "blue" to "#0EA5E9",
        "teal" to "#14B8A6",
        "yellow" to "#FACC15",
        "orange" to "#F97316",
        "purple" to "#8B5CF6",
        "gray" to "#64748B",
        "grey" to "#64748B",
        "transparent" to "#00000000",
    )
}
