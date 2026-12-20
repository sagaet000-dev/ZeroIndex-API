package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CodeBlockBackground
import com.example.ui.theme.CodeBlockBorder
import com.example.ui.theme.CodeBlockHeaderBackground
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SignalMint
import com.example.ui.theme.SyntaxAnnotation
import com.example.ui.theme.SyntaxComment
import com.example.ui.theme.SyntaxFunction
import com.example.ui.theme.SyntaxKeyword
import com.example.ui.theme.SyntaxNumber
import com.example.ui.theme.SyntaxPlainText
import com.example.ui.theme.SyntaxString
import kotlinx.coroutines.delay

@Composable
fun CodeBlockCard(
    code: String,
    languageHint: String,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    val resolvedLanguage = remember(languageHint, code) {
        detectCodeLanguage(languageHint, code)
    }
    val highlightedCode = remember(code, resolvedLanguage) {
        highlightSyntax(code.trimEnd(), resolvedLanguage)
    }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2_000)
            copied = false
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(14.dp),
        color = CodeBlockBackground,
        border = BorderStroke(1.dp, CodeBlockBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // IDE-style header bar with language tag and 1-tap copy button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CodeBlockHeaderBackground)
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = resolvedLanguage.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold
                    )
                }

                TextButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(code.trimEnd()))
                        copied = true
                    },
                    modifier = Modifier.testTag("copy_code_button")
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.chat_copy_code),
                        tint = if (copied) SignalMint else SyntaxPlainText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(if (copied) R.string.chat_copied else R.string.chat_copy_code),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (copied) SignalMint else SyntaxPlainText
                    )
                }
            }

            // Horizontally scrollable syntax-highlighted code viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                SelectionContainer {
                    Text(
                        text = highlightedCode,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = SyntaxPlainText
                    )
                }
            }
        }
    }
}

internal fun detectCodeLanguage(hint: String, code: String): String {
    val cleanHint = hint.trim().lowercase()
    if (cleanHint.isNotEmpty()) {
        return when (cleanHint) {
            "kt" -> "kotlin"
            "py" -> "python"
            "js" -> "javascript"
            "ts" -> "typescript"
            "tsx" -> "tsx"
            "jsx" -> "jsx"
            "c++" -> "cpp"
            "cs" -> "csharp"
            "sh" -> "bash"
            "yml" -> "yaml"
            else -> cleanHint
        }
    }

    val sample = code.trim()
    return when {
        sample.contains("fun ") && (sample.contains("val ") || sample.contains("var ") || sample.contains("@Composable")) -> "kotlin"
        sample.contains("def ") && (sample.contains("import ") || sample.contains("print(") || sample.contains(":")) -> "python"
        sample.contains("#include") || sample.contains("std::") -> "cpp"
        sample.contains("<!DOCTYPE") || sample.contains("<html") || sample.contains("</div>") -> "html"
        sample.contains("SELECT ", ignoreCase = true) && sample.contains("FROM ", ignoreCase = true) -> "sql"
        sample.contains("const ") || sample.contains("function ") || sample.contains("=>") -> "javascript"
        sample.startsWith("{") && sample.endsWith("}") && sample.contains("\":") -> "json"
        sample.contains("public class ") || sample.contains("System.out.println") -> "java"
        sample.contains("color:") && sample.contains("{") && sample.contains(";") -> "css"
        else -> "code"
    }
}

private val COMMON_KEYWORDS = setOf(
    // Kotlin / Java / Swift / C#
    "fun", "val", "var", "class", "object", "interface", "enum", "sealed", "data",
    "package", "import", "return", "if", "else", "when", "for", "while", "do",
    "try", "catch", "finally", "throw", "private", "public", "protected", "internal",
    "override", "suspend", "companion", "true", "false", "null", "this", "super",
    "new", "static", "final", "void", "abstract", "extends", "implements",
    // Python
    "def", "lambda", "from", "as", "with", "pass", "break", "continue", "elif",
    "None", "True", "False", "and", "or", "not", "in", "is", "async", "await", "yield",
    // JS / TS
    "const", "let", "function", "export", "default", "typeof", "instanceof", "undefined",
    // C / C++
    "int", "float", "double", "char", "bool", "auto", "struct", "namespace", "using",
    "include", "std", "template", "typename", "const", "constexpr",
    // SQL
    "SELECT", "FROM", "WHERE", "INSERT", "INTO", "VALUES", "UPDATE", "DELETE", "CREATE", "TABLE"
)

private val TOKEN_REGEX = Regex(
    pattern = "(//[^\\n]*|#[^\\n]*|/\\*[\\s\\S]*?\\*/)|(\"\"\"[\\s\\S]*?\"\"\"|\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'|`(?:\\\\.|[^`\\\\])*`)|(@[A-Za-z_][A-Za-z0-9_]*)|(\\b\\d+(?:\\.\\d+)?\\b)|(\\b[A-Za-z_][A-Za-z0-9_]*\\b(?=\\s*\\())|(\\b[A-Za-z_][A-Za-z0-9_]*\\b)"
)

private fun highlightSyntax(code: String, language: String): AnnotatedString {
    val supportsHashComment = language in setOf("python", "bash", "yaml", "ruby", "shell")
    return buildAnnotatedString {
        append(code)
        TOKEN_REGEX.findAll(code).forEach { match ->
            val range = match.range
            val value = match.value
            val style = when {
                match.groups[1] != null -> {
                    if (value.startsWith("#") && !supportsHashComment && !value.startsWith("#include")) {
                        null
                    } else if (value.startsWith("#include")) {
                        SpanStyle(color = SyntaxAnnotation, fontWeight = FontWeight.Medium)
                    } else {
                        SpanStyle(color = SyntaxComment, fontStyle = FontStyle.Italic)
                    }
                }
                match.groups[2] != null -> SpanStyle(color = SyntaxString)
                match.groups[3] != null -> SpanStyle(color = SyntaxAnnotation, fontWeight = FontWeight.Medium)
                match.groups[4] != null -> SpanStyle(color = SyntaxNumber)
                match.groups[5] != null -> {
                    if (value in COMMON_KEYWORDS) {
                        SpanStyle(color = SyntaxKeyword, fontWeight = FontWeight.SemiBold)
                    } else {
                        SpanStyle(color = SyntaxFunction)
                    }
                }
                match.groups[6] != null -> {
                    if (value in COMMON_KEYWORDS || (language == "sql" && value.uppercase() in COMMON_KEYWORDS)) {
                        SpanStyle(color = SyntaxKeyword, fontWeight = FontWeight.SemiBold)
                    } else {
                        null
                    }
                }
                else -> null
            }

            if (style != null) {
                addStyle(style, range.first, range.last + 1)
            }
        }
    }
}
