package com.splitsafe.api

import java.nio.file.Files
import java.nio.file.Path
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.*

@RestController
class ExportController(
    private val receipts: ReceiptRepository,
    private val writer: PdfWriter,
) {
    private val folder = Path.of("/var/splitsafe/exports")

    /** Creates a PDF with all receipts of the group and returns its file name. */
    @PostMapping("/groups/{id}/export")
    fun create(@PathVariable id: Long, caller: Caller): ExportView {
        val name = "group-$id-${System.currentTimeMillis()}.pdf"
        Files.write(folder.resolve(name), writer.write(receipts.findByGroup(id, "date")))
        return ExportView(name)
    }

    @GetMapping("/exports", produces = [MediaType.APPLICATION_PDF_VALUE])
    fun download(@RequestParam name: String, caller: Caller): ByteArray {
        if (!name.endsWith(".pdf")) throw NotFound()
        return Files.readAllBytes(folder.resolve(name))
    }
}
