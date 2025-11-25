package my.projects.aiproject.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.util.Log
import androidx.core.content.FileProvider
import com.itextpdf.kernel.colors.ColorConstants
import com.itextpdf.kernel.geom.PageSize
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Text
import com.itextpdf.layout.properties.TextAlignment
import my.projects.aiproject.data.MeetingNote
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Utility class for exporting meeting notes to PDF format
 */
class PdfExportUtil(private val context: Context) {
    
    private val TAG = "PdfExportUtil"

    /**
     * Exports a meeting note to PDF and returns the Uri of the created file
     * @param note The meeting note to export
     * @return Result containing the URI of the created PDF file, or an exception if failed
     */
    fun exportNoteToPdf(note: MeetingNote): Result<Uri> {
        return try {
            // Create file in the app's private documents directory
            val fileName = generateFileName(note)
            val filePath = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)
            
            // Create PDF document
            val pdfWriter = PdfWriter(FileOutputStream(filePath))
            val pdfDocument = PdfDocument(pdfWriter)
            val document = Document(pdfDocument, PageSize.A4)
            
            // Add meeting title
            val title = Paragraph(note.title)
                .setFontSize(20f)
                .setBold()
                .setTextAlignment(TextAlignment.CENTER)
            document.add(title)
            
            // Add date
            val dateFormat = SimpleDateFormat("MMMM d, yyyy 'at' h:mm a", Locale.getDefault())
            val dateText = Paragraph(dateFormat.format(note.date))
                .setFontSize(12f)
                .setItalic()
                .setTextAlignment(TextAlignment.CENTER)
            document.add(dateText)
            
            // Add duration and participants
            val metadataText = Paragraph("Duration: ${note.duration} minutes | Participants: ${note.participants.joinToString(", ")}")
                .setFontSize(12f)
                .setTextAlignment(TextAlignment.CENTER)
            document.add(metadataText)
            
            document.add(Paragraph("\n"))
            
            // Add summary section
            document.add(
                Paragraph("Summary")
                    .setFontSize(16f)
                    .setBold()
                    .setTextAlignment(TextAlignment.LEFT)
            )
            document.add(Paragraph(note.summary).setFontSize(12f))
            
            document.add(Paragraph("\n"))
            
            // Add transcription section
            document.add(
                Paragraph("Full Transcription")
                    .setFontSize(16f)
                    .setBold()
                    .setTextAlignment(TextAlignment.LEFT)
            )
            document.add(Paragraph(note.fullTranscription).setFontSize(12f))
            
            // Close the document
            document.close()
            
            // Get URI using FileProvider
            val fileUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                filePath
            )
            
            Log.d(TAG, "PDF created successfully at: ${filePath.absolutePath}")
            
            Result.success(fileUri)
        } catch (e: Exception) {
            Log.e(TAG, "Error creating PDF: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Shares the PDF file using the Android share sheet
     * @param pdfUri The URI of the PDF file to share
     */
    fun sharePdf(pdfUri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, pdfUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Meeting Note PDF")
        context.startActivity(chooser)
    }
    
    /**
     * Generates a filename for the PDF based on the meeting note details
     */
    private fun generateFileName(note: MeetingNote): String {
        val dateFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        val dateStr = dateFormat.format(note.date)
        val sanitizedTitle = note.title.replace(Regex("[^a-zA-Z0-9]"), "_")
        return "Meeting_${sanitizedTitle}_${dateStr}.pdf"
    }
} 