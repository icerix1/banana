"""Builds the helper archives Banana loads on the device from published libraries plus the own bridges in tools/libs-src:
   assets/java-tools/javaparser.jar (JavaParser core, Apache-2.0 option of its dual licence) assets/java-tools/words.jar (Snowball Spanish stemmer, BSD) and assets/java-tools/d8.jar (Android's D8 converter from the R8 project, BSD-3-Clause, published in Google's Maven).
   assets/java-tools/page.jar (jsoup, MIT) too. LIBS_DIR must hold the jars exactly as published; their SHA-256 is checked here."""
from pathlib import Path
import os,zipfile,tempfile,subprocess,hashlib,json
root=Path(__file__).resolve().parents[1];tools=Path(os.environ['ANDROID_TOOLS']);api=Path(os.environ['ANDROID_JAR']);libs=Path(os.environ['LIBS_DIR'])
PARSER=('javaparser-core-3.28.2.jar','https://repo1.maven.org/maven2/com/github/javaparser/javaparser-core/3.28.2/javaparser-core-3.28.2.jar','b5499a3b1c40b16c0671fabe478c9aafeab38160c6fde74a6c13f42d86716ecd')
WORDS=('snowball-stemmer-1.3.0.581.1.jar','https://repo1.maven.org/maven2/com/github/rholder/snowball-stemmer/1.3.0.581.1/snowball-stemmer-1.3.0.581.1.jar','07f871ee8ebc73709b8ec80f97d61a87254fd45c5f8d5884f55c340050d2df9e')
PAGE=('jsoup-1.17.2.jar','https://repo1.maven.org/maven2/org/jsoup/jsoup/1.17.2/jsoup-1.17.2.jar','f60b33b38e9d7ac93eaaa68a6c70f706bb99036494b2e2add2bfee11d09ac6f5')
D8=('r8-4.0.63.jar','https://dl.google.com/dl/android/maven2/com/android/tools/r8/4.0.63/r8-4.0.63.jar','cc63714e394ff9e5b013e874415f390075967280c9c8ed7cabbb36188097d388')
def sha(p):return hashlib.sha256(Path(p).read_bytes()).hexdigest()
def build(lib,bridge,keep,target,minapi,licence,note,extra=lambda n:False,shrink=None,resources=lambda n:False):
 upstream=libs/lib[0]
 if sha(upstream)!=lib[2]:raise SystemExit('Unexpected '+lib[0])
 with tempfile.TemporaryDirectory() as tmp:
  p=Path(tmp);classes=p/'bridge';classes.mkdir();source=p/'in.jar'
  if bridge:subprocess.run(['java','-jar',os.environ['ECJ_JAR'],'-8','-nowarn','-encoding','UTF-8','-classpath',str(api)+os.pathsep+str(upstream),'-d',str(classes),str(root/'tools/libs-src/com/bananalab/tools'/bridge)],check=True)
  with zipfile.ZipFile(upstream) as z,zipfile.ZipFile(source,'w',zipfile.ZIP_DEFLATED) as out:
   for name in sorted(z.namelist()):
    if name.endswith('.class') and keep(name):out.writestr(name,z.read(name))
   for f in sorted(classes.rglob('*.class')):out.write(f,f.relative_to(classes).as_posix())
  if shrink:
   # R8 (the same published jar) removes from itself everything D8 does not reach; what is kept is listed in tools/d8-keep.txt.
   small=p/'small.jar';subprocess.run(['java','-Xmx3g','-cp',str(upstream),'com.android.tools.r8.R8','--classfile','--release','--output',str(small),'--pg-conf',str(root/'tools'/shrink),'--lib',str(api),str(source)],check=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
   with zipfile.ZipFile(small) as z,zipfile.ZipFile(source,'w',zipfile.ZIP_DEFLATED) as out:
    for name in sorted(z.namelist()):
     if name.endswith('.class'):out.writestr(name,z.read(name))
  if os.environ.get('LIBS_JVM_OUT'):
   import shutil;shutil.copyfile(source,Path(os.environ['LIBS_JVM_OUT'])/target)
   with zipfile.ZipFile(upstream) as up,zipfile.ZipFile(Path(os.environ['LIBS_JVM_OUT'])/target,'a',zipfile.ZIP_DEFLATED) as jvm:
    for name in sorted(up.namelist()):
     if resources(name):jvm.writestr(name,up.read(name))
  subprocess.run([str(tools/'d8'),'--release','--min-api',str(minapi),'--lib',str(api),'--output',str(p),str(source)],check=True)
  dexes=sorted(p.glob('classes*.dex'))
  out=root/'assets/java-tools'/target
  with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
   for d in dexes:
    info=zipfile.ZipInfo(d.name,(1980,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,d.read_bytes())
   with zipfile.ZipFile(upstream) as up:
    for name in sorted(up.namelist()):
     if extra(name) or resources(name):
      info=zipfile.ZipInfo(name,(1980,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,up.read(name))
  (root/'assets/java-tools'/(target[:-4]+'-provenance.json')).write_text(json.dumps({'source':lib[1],'license':licence,'content':note,'min_api':minapi,'upstream_sha256':lib[2],'sha256':sha(out)}))
build(PARSER,'LibBridge.java',lambda n:n.startswith('com/github/javaparser/'),'javaparser.jar',24,'Apache-2.0 (dual LGPL-3.0-or-later / Apache-2.0; used under Apache-2.0)','javaparser-core classes unchanged plus own bridge com.bananalab.tools.LibBridge; D8 min-api24')
build(WORDS,'LibWords.java',lambda n:n in('org/tartarus/snowball/SnowballProgram.class','org/tartarus/snowball/Among.class','org/tartarus/snowball/SnowballStemmer.class','org/tartarus/snowball/ext/spanishStemmer.class'),'words.jar',23,'BSD-3-Clause','Snowball runtime and Spanish stemmer classes unchanged plus own bridge com.bananalab.tools.LibWords; D8 min-api23')
build(D8,None,lambda n:True,'d8.jar',26,'BSD-3-Clause (R8 project; third-party notices inside its LICENSE file, kept in the archive)','r8 classes reduced by R8 itself to what com.android.tools.r8.D8 reaches (tools/d8-keep.txt, no renaming); D8 min-api26; LICENSE and version file kept',lambda n:n in('LICENSE','r8-version.properties'),shrink='d8-keep.txt')
build(PAGE,'LibPage.java',lambda n:n.startswith('org/jsoup/'),'page.jar',24,'MIT','jsoup classes unchanged plus own bridge com.bananalab.tools.LibPage; D8 min-api24; its character tables and licence kept',lambda n:n=='META-INF/LICENSE',resources=lambda n:n.startswith('org/jsoup/') and not n.endswith('.class') and not n.endswith('/'))
