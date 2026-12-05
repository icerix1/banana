package com.bananalab.lite;
import java.io.*;import java.util.*;import java.util.zip.*;
/** Banana 0.93: spreadsheets and presentations read with the own zip-and-markup reader, and dates said in words worked out with the calendar. */
public final class Stage100ReadMoreCheck {
 static int checks;
 static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
 static byte[] zip(String... namesAndTexts)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();try(ZipOutputStream z=new ZipOutputStream(out)){for(int i=0;i<namesAndTexts.length;i+=2){z.putNextEntry(new ZipEntry(namesAndTexts[i]));z.write(namesAndTexts[i+1].getBytes("UTF-8"));z.closeEntry();}}return out.toByteArray();}
 static String[] read(byte[] file)throws IOException{return BookFiles.read(new ByteArrayInputStream(file));}
 public static void main(String[] args)throws Exception{
  // PowerPoint: slides in the order of their number, not of the zip
  String slide="<p:sld xmlns:a=\"x\"><p:txBody><a:p><a:r><a:t>%s</a:t></a:r></a:p><a:p><a:r><a:t>%s</a:t></a:r><a:r><a:t> %s</a:t></a:r></a:p></p:txBody></p:sld>";
  String[] deck=read(zip("ppt/presentation.xml","<p:presentation/>","ppt/slides/slide10.xml",String.format(slide,"Cierre","Gracias por","venir"),"ppt/slides/slide2.xml",String.format(slide,"Ventas &amp; costos","Subieron un","12 %"),"ppt/slides/slide1.xml",String.format(slide,"Informe anual","Resultados del","año 2026"),"ppt/slides/_rels/slide1.xml.rels","<x/>"));
  check(deck[0].equals("presentación de PowerPoint")&&deck[1].equals("Diapositiva 1\nInforme anual\nResultados del año 2026\n\nDiapositiva 2\nVentas & costos\nSubieron un 12 %\n\nDiapositiva 3\nCierre\nGracias por venir"),"slides: "+deck[1]);
  // Excel: shared texts, numbers, inline texts, booleans, empty cells, two sheets with their names
  String shared="<sst><si><t>Producto</t></si><si><t>Precio</t></si><si><r><t>Yerba </t></r><r><t>mate</t></r></si><si><t>Azúcar &amp; sal</t></si><si/></sst>",book="<workbook><sheets><sheet name=\"Lista de precios\" sheetId=\"1\" r:id=\"rId1\"/><sheet name=\"Notas\" sheetId=\"2\" r:id=\"rId2\"/></sheets></workbook>";
  String one="<worksheet><sheetData><row r=\"1\"><c r=\"A1\" t=\"s\"><v>0</v></c><c r=\"B1\" t=\"s\"><v>1</v></c></row><row r=\"2\"><c r=\"A2\" t=\"s\"><v>2</v></c><c r=\"B2\"><v>1850.5</v></c><c r=\"C2\" t=\"b\"><v>1</v></c></row><row r=\"3\"><c r=\"A3\" t=\"s\"><v>3</v></c><c r=\"B3\" s=\"4\"/><c r=\"C3\"><f>B2*2</f><v>3701</v></c></row><row r=\"4\"><c r=\"A4\" t=\"s\"><v>4</v></c></row></sheetData></worksheet>",two="<worksheet><sheetData><row><c t=\"inlineStr\"><is><t>Revisar en marzo</t></is></c><c t=\"s\"><v>99</v></c></row></sheetData></worksheet>";
  String[] sheet=read(zip("xl/workbook.xml",book,"xl/sharedStrings.xml",shared,"xl/worksheets/sheet2.xml",two,"xl/worksheets/sheet1.xml",one));
  check(sheet[0].equals("planilla de Excel")&&sheet[1].equals("Lista de precios\nProducto | Precio\nYerba mate | 1850.5 | VERDADERO\nAzúcar & sal | 3701\n\nNotas\nRevisar en marzo"),"sheets: "+sheet[1]);
  // OpenDocument spreadsheet and presentation: named for what they are
  String ods="<office:document-content><office:body><office:spreadsheet><table:table><table:table-row><table:table-cell><text:p>Mes</text:p></table:table-cell><table:table-cell><text:p>Total</text:p></table:table-cell></table:table-row><table:table-row><table:table-cell><text:p>Enero</text:p></table:table-cell><table:table-cell><text:p>120</text:p></table:table-cell></table:table-row></table:table></office:spreadsheet></office:body></office:document-content>";
  String[] open=read(zip("mimetype","application/vnd.oasis.opendocument.spreadsheet","content.xml",ods));check(open[0].equals("planilla OpenDocument")&&open[1].contains("Mes")&&open[1].contains("Enero")&&open[1].contains("120"),"ods: "+open[0]+" · "+open[1]);
  check(BookFiles.named("Ventas.XLSX")&&BookFiles.named("clase.pptx")&&BookFiles.named("a.ods")&&BookFiles.named("a.odp")&&BookFiles.named("libro.epub")&&!BookFiles.named("foto.png"),"names accepted");
  try{read(zip("xl/workbook.xml",book,"xl/worksheets/sheet1.xml","<worksheet><sheetData/></worksheet>"));check(false,"an empty sheet must say so");}catch(IOException e){check(e.getMessage().contains("no tiene texto"),"empty sheet: "+e.getMessage());}
  check(read(zip("word/document.xml","<w:document><w:body><w:p><w:r><w:t>Un documento de Word de siempre sigue leyéndose igual.</w:t></w:r></w:p></w:body></w:document>"))[0].equals("documento de Word"),"Word as before");
  // Dates said in words. Fixed clock: Saturday 5 December 2026
  TimeZone zone=LocalDates.zone;long now=LocalDates.now;LocalDates.zone=TimeZone.getTimeZone("UTC");LocalDates.now=1796472000000L;
  try{String[][] cases={{"qué fecha es el martes que viene","martes 8 de diciembre de 2026"},{"qué día cae el próximo viernes","viernes 11 de diciembre de 2026"},{"qué fecha es el sábado que viene","sábado 12 de diciembre de 2026"},{"qué fecha es este sábado","Es hoy, sábado 5 de diciembre de 2026"},{"qué fecha es el domingo","domingo 6 de diciembre de 2026 (mañana)"},{"qué fecha fue el viernes pasado","Fue el viernes 4 de diciembre de 2026 (ayer)"},{"qué fecha fue el sábado pasado","Fue el sábado 28 de noviembre de 2026"},{"qué fecha es pasado mañana","lunes 7 de diciembre de 2026"},{"qué fecha fue anteayer","jueves 3 de diciembre de 2026"},{"cuándo es fin de mes","jueves 31 de diciembre de 2026"},{"cuánto falta para fin de mes","Faltan 26 días"},{"cuántos días faltan para el martes que viene","Faltan 3 días"},{"qué fecha será en tres días","martes 8 de diciembre de 2026"},{"qué fecha es dentro de un año","domingo 5 de diciembre de 2027"},{"qué fecha fue hace dos semanas","sábado 21 de noviembre de 2026"},{"qué fecha será dentro de 2 semanas","sábado 19 de diciembre de 2026"},{"qué día de la semana fue el 9 de julio de 1816","fue martes"},{"cuántos días faltan para navidad","Faltan 20 días"}};
   for(String[] c:cases){String got=LocalDates.reply(c[0]);check(got!=null&&got.contains(c[1]),c[0]+" → "+got);}
   for(String not:new String[]{"qué hizo el martes pasado el presidente","el martes que viene voy al médico","qué es un domingo","contame del viernes"})check(LocalDates.reply(not)==null,"not a date question: "+not+" → "+LocalDates.reply(not));
  }finally{LocalDates.zone=zone;LocalDates.now=now;}
  System.out.println("Stage100ReadMoreCheck OK ("+checks+" checks)");
 }
}
