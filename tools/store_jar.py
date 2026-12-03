"""Rewrites a jar with the same entries and bytes but without compressing each entry, so that the APK compresses the whole
   archive at once (much smaller for many small class files). Used once for assets/java-tools/boot.jar in Banana 0.87."""
import sys,zipfile,io
p=sys.argv[1];src=zipfile.ZipFile(p);buf=io.BytesIO()
with zipfile.ZipFile(buf,'w',zipfile.ZIP_STORED) as z:
 for e in src.infolist():
  i=zipfile.ZipInfo(e.filename,e.date_time);i.compress_type=zipfile.ZIP_STORED;i.external_attr=e.external_attr;z.writestr(i,src.read(e.filename))
src.close();open(p,'wb').write(buf.getvalue())
