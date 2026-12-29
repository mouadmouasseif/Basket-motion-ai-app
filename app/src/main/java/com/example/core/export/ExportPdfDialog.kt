package com.example.core.export

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.CharcoalCard
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.CrimsonAlert
import com.example.core.designsystem.ElectricCyan
import com.example.core.designsystem.EmeraldSuccess
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun ExportPdfDialog(
    report: TrainingReportData,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isWorking by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val savedOkMsg = stringResource(R.string.pdf_saved_success)
    val errorMsg = stringResource(R.string.pdf_export_error)
    val shareTitle = stringResource(R.string.pdf_share_chooser_title)
    val suggestedName = remember(report) {
        sanitizePdfFileName(report.activePlan?.title ?: "biomechanics_${report.filterLabel}")
    }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isWorking = true
        isError = false
        statusText = null
        scope.launch {
            val res = writeTrainingReportPdfToUri(context, uri, report)
            isWorking = false
            res.onSuccess {
                statusText = savedOkMsg
                isError = false
            }.onFailure { err ->
                statusText = err.localizedMessage ?: errorMsg
                isError = true
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isWorking) onDismiss() },
        containerColor = CharcoalCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = CourtGold)
                Text(
                    text = stringResource(R.string.pdf_dialog_title),
                    color = TextPrimary
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(
                        R.string.pdf_dialog_summary_fmt,
                        report.sessions.size,
                        report.activePlan?.title ?: stringResource(R.string.pdf_no_plan_included)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { createDocLauncher.launch(suggestedName) },
                    enabled = !isWorking,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CourtGold,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pdf_save_device_button")
                ) {
                    if (isWorking) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ObsidianBg, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.pdf_save_device_cta), fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        isWorking = true
                        isError = false
                        statusText = null
                        scope.launch {
                            val res = createShareableTrainingReportPdf(context, report)
                            isWorking = false
                            res.onSuccess { uri ->
                                launchSharePdfIntent(context, uri, shareTitle)
                                onDismiss()
                            }.onFailure { err ->
                                statusText = err.localizedMessage ?: errorMsg
                                isError = true
                            }
                        }
                    },
                    enabled = !isWorking,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pdf_share_coach_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.pdf_share_coach_cta), color = TextPrimary)
                }
                if (statusText != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = statusText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) CrimsonAlert else EmeraldSuccess
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isWorking
            ) {
                Text(stringResource(R.string.teams_close_btn), color = TextSecondary)
            }
        }
    )
}
