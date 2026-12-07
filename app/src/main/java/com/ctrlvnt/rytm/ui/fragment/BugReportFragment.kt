package com.ctrlvnt.rytm.ui.fragment

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import com.ctrlvnt.rytm.ui.components.ReportedIssueItem
import com.ctrlvnt.rytm.ui.services.GithubIssueReporter
import com.ctrlvnt.rytm.ui.theme.RYTMTheme
import com.ctrlvnt.rytm.ui.theme.RedPrimary
import org.json.JSONArray
import org.json.JSONObject

data class ReportedIssue(val title: String, val url: String)

class BugReportFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setContent {
                RYTMTheme {
                    BugReportScreen(
                        onBack = { parentFragmentManager.popBackStack() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BugReportScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val PREFS_NAME = "bug_report_prefs"
    val ISSUES_KEY = "saved_issues"

    var titleText by remember { mutableStateOf("") }
    var descText by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    var reportedIssues by remember { mutableStateOf(emptyList<ReportedIssue>()) }

    fun loadIssues() {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val jsonString = prefs.getString(ISSUES_KEY, null)
        val list = mutableListOf<ReportedIssue>()
        if (!jsonString.isNullOrEmpty()) {
            try {
                val jsonArray = JSONArray(jsonString)
                for (i in 0 until jsonArray.length()) {
                    val jsonObj = jsonArray.getJSONObject(i)
                    list.add(ReportedIssue(jsonObj.getString("title"), jsonObj.getString("url")))
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        reportedIssues = list
    }

    fun saveIssues(newList: List<ReportedIssue>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val jsonArray = JSONArray()
        for (issue in newList) {
            val jsonObject = JSONObject().apply {
                put("title", issue.title)
                put("url", issue.url)
            }
            jsonArray.put(jsonObject)
        }
        prefs.edit().putString(ISSUES_KEY, jsonArray.toString()).apply()
        reportedIssues = newList
    }

    LaunchedEffect(Unit) {
        loadIssues()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Report a Bug") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = titleText,
                onValueChange = {
                    titleText = it
                    if (it.isNotBlank()) titleError = false
                },
                label = { Text("Issue Title (Required)") },
                isError = titleError,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (titleError) {
                Text(
                    text = "Title is required",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = descText,
                onValueChange = { descText = it },
                label = { Text("Description") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val title = titleText.trim()
                    if (title.isEmpty()) {
                        titleError = true
                        return@Button
                    }

                    isSubmitting = true
                    Toast.makeText(context, "Sending report...", Toast.LENGTH_SHORT).show()

                    GithubIssueReporter.reportBug(
                        context = context,
                        title = title,
                        description = descText.trim().ifEmpty { null },
                        onSuccess = { issueUrl ->
                            isSubmitting = false
                            val updated = listOf(ReportedIssue(title, issueUrl)) + reportedIssues
                            saveIssues(updated)
                            titleText = ""
                            descText = ""
                            Toast.makeText(context, "Report sent successfully!", Toast.LENGTH_LONG).show()
                        },
                        onError = {
                            isSubmitting = false
                            Toast.makeText(context, "Failed to send report", Toast.LENGTH_LONG).show()
                        }
                    )
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Send Report", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "My Reported Issues",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(reportedIssues) { issue ->
                    ReportedIssueItem(
                        issue = issue,
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(issue.url))
                            context.startActivity(intent)
                        },
                        onDelete = {
                            val updated = reportedIssues.toMutableList().apply { remove(issue) }
                            saveIssues(updated)
                            Toast.makeText(context, "Issue removed", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}
