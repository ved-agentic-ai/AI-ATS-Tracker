// High Resolution PDF Exporter using html2canvas & jsPDF

import html2canvas from 'html2canvas';
import jsPDF from 'jspdf';

export async function exportElementToPDF(elementId, fileName = "Resume.pdf") {
  const element = document.getElementById(elementId);
  if (!element) {
    console.error(`Element #${elementId} not found for PDF export.`);
    // Fallback to window print if element is missing
    window.print();
    return;
  }

  try {
    // Hide visual badges/outlines temporarily during capture
    const canvas = await html2canvas(element, {
      scale: 2, // High DPI resolution for crisp text
      useCORS: true,
      logging: false,
      backgroundColor: "#ffffff",
      windowWidth: 1200
    });

    const imgData = canvas.toDataURL("image/png");
    
    // Create A4 PDF (210mm x 297mm)
    const pdf = new jsPDF({
      orientation: "portrait",
      unit: "mm",
      format: "a4"
    });

    const imgWidth = 210;
    const pageHeight = 297;
    const imgHeight = (canvas.height * imgWidth) / canvas.width;
    let heightLeft = imgHeight;
    let position = 0;

    pdf.addImage(imgData, "PNG", 0, position, imgWidth, imgHeight);
    heightLeft -= pageHeight;

    // Handle multi-page documents seamlessly
    while (heightLeft > 0) {
      position = heightLeft - imgHeight;
      pdf.addPage();
      pdf.addImage(imgData, "PNG", 0, position, imgWidth, imgHeight);
      heightLeft -= pageHeight;
    }

    pdf.save(fileName);
  } catch (err) {
    console.error("PDF export error:", err);
    // Print fallback
    window.print();
  }
}
