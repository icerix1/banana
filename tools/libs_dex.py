"""Builds the helper archives Banana loads on the device from published libraries plus the own bridges in tools/libs-src:
   assets/java-tools/javaparser.jar (JavaParser core, Apache-2.0 option of its dual licence) assets/java-tools/words.jar (Snowball Spanish stemmer, BSD) and assets/java-tools/d8.jar (Android's D8 converter from the R8 project, BSD-3-Clause, published in Google's Maven).
   assets/java-tools/page.jar (jsoup, MIT) too. LIBS_DIR must hold the jars exactly as published; their SHA-256 is checked here."""
from pathlib import Path
import os,zipfile,tempfile,subprocess,hashlib,json
root=Path(__file__).resolve().parents[1];tools=Path(os.environ['ANDROID_TOOLS']);api=Path(os.environ['ANDROID_JAR']);libs=Path(os.environ['LIBS_DIR'])
PARSER=('javaparser-core-3.28.2.jar','https://repo1.maven.org/maven2/com/github/javaparser/javaparser-core/3.28.2/javaparser-core-3.28.2.jar','b5499a3b1c40b16c0671fabe478c9aafeab38160c6fde74a6c13f42d86716ecd')
WORDS=('snowball-stemmer-1.3.0.581.1.jar','https://repo1.maven.org/maven2/com/github/rholder/snowball-stemmer/1.3.0.581.1/snowball-stemmer-1.3.0.581.1.jar','07f871ee8ebc73709b8ec80f97d61a87254fd45c5f8d5884f55c340050d2df9e')
XZ=('xz-1.9.jar','https://repo1.maven.org/maven2/org/tukaani/xz/1.9/xz-1.9.jar','211b306cfc44f8f96df3a0a3ddaf75ba8c5289eed77d60d72f889bb855f535e5')
READER=('readability4j-1.0.8.jar','https://repo1.maven.org/maven2/net/dankito/readability4j/readability4j/1.0.8/readability4j-1.0.8.jar','515bca66af21b7aca2c451bd75d7fa8c05df25ad74e0243047fa11e0ce2d9223')
KOTLIN=('kotlin-stdlib-1.3.72.jar','https://repo1.maven.org/maven2/org/jetbrains/kotlin/kotlin-stdlib/1.3.72/kotlin-stdlib-1.3.72.jar','3856a7349ebacd6d1be6802b2fed9c4dc2c5a564ea92b6b945ac988243d4b16b')
SLF4J=('slf4j-api-1.7.25.jar','https://repo1.maven.org/maven2/org/slf4j/slf4j-api/1.7.25/slf4j-api-1.7.25.jar','18c4a0095d5c1da6b817592e767bb23d29dd2f560ad74df75ff3961dbde25b79')
COMPILER=('ecj-3.26.0.jar','https://repo1.maven.org/maven2/org/eclipse/jdt/ecj/3.26.0/ecj-3.26.0.jar','ac0ba5876eaf7ebb47749a0d1be179c51f194b9dd0b875d1c09e1b530f5a2db5')
PAGE=('jsoup-1.17.2.jar','https://repo1.maven.org/maven2/org/jsoup/jsoup/1.17.2/jsoup-1.17.2.jar','f60b33b38e9d7ac93eaaa68a6c70f706bb99036494b2e2add2bfee11d09ac6f5')
RHINO=('rhino-1.7.15.jar','https://repo1.maven.org/maven2/org/mozilla/rhino/1.7.15/rhino-1.7.15.jar','2427fdcbc149ca0a25ccfbb7c71b01f39ad42708773a47816cd2342861766b63')
D8=('r8-4.0.63.jar','https://dl.google.com/dl/android/maven2/com/android/tools/r8/4.0.63/r8-4.0.63.jar','cc63714e394ff9e5b013e874415f390075967280c9c8ed7cabbb36188097d388')
def sha(p):return hashlib.sha256(Path(p).read_bytes()).hexdigest()
def build(lib,bridge,keep,target,minapi,licence,note,extra=lambda n:False,shrink=None,resources=lambda n:False,more=()):
 upstream=libs/lib[0]
 for other in (lib,)+tuple(more):
  if sha(libs/other[0])!=other[2]:raise SystemExit('Unexpected '+other[0])
 with tempfile.TemporaryDirectory() as tmp:
  p=Path(tmp);classes=p/'bridge';classes.mkdir();source=p/'in.jar'
  if bridge:subprocess.run(['java','-jar',os.environ['ECJ_JAR'],'-8','-nowarn','-encoding','UTF-8','-classpath',os.pathsep.join([str(api),str(upstream)]+[str(libs/o[0]) for o in more]),'-d',str(classes),str(root/'tools/libs-src/com/bananalab/tools'/bridge)],check=True)
  with zipfile.ZipFile(upstream) as z,zipfile.ZipFile(source,'w',zipfile.ZIP_DEFLATED) as out:
   for name in sorted(z.namelist()):
    if name.endswith('.class') and keep(name):out.writestr(name,z.read(name))
   for other in more:
    with zipfile.ZipFile(libs/other[0]) as o:
     for name in sorted(o.namelist()):
      if name.endswith('.class') and not name.startswith('META-INF/'):out.writestr(name,o.read(name))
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
    info=zipfile.ZipInfo(d.name,(1980,1,1,0,0,0));info.compress_type=zipfile.ZIP_STORED;z.writestr(info,d.read_bytes())
   with zipfile.ZipFile(upstream) as up:
    for name in sorted(up.namelist()):
     if extra(name) or resources(name):
      info=zipfile.ZipInfo(name,(1980,1,1,0,0,0));info.compress_type=zipfile.ZIP_STORED;z.writestr(info,up.read(name))
  (root/'assets/java-tools'/(target[:-4]+'-provenance.json')).write_text(json.dumps({'also':[{'source':o[1],'upstream_sha256':o[2]} for o in more],'source':lib[1],'license':licence,'content':note,'min_api':minapi,'upstream_sha256':lib[2],'sha256':sha(out)}))
build(PARSER,'LibBridge.java',lambda n:n.startswith('com/github/javaparser/'),'javaparser.jar',24,'Apache-2.0 (dual LGPL-3.0-or-later / Apache-2.0; used under Apache-2.0)','javaparser-core classes unchanged plus own bridge com.bananalab.tools.LibBridge; D8 min-api24')
build(WORDS,'LibWords.java',lambda n:n in('org/tartarus/snowball/SnowballProgram.class','org/tartarus/snowball/Among.class','org/tartarus/snowball/SnowballStemmer.class','org/tartarus/snowball/ext/spanishStemmer.class'),'words.jar',23,'BSD-3-Clause','Snowball runtime and Spanish stemmer classes unchanged plus own bridge com.bananalab.tools.LibWords; D8 min-api23')
build(D8,None,lambda n:True,'d8.jar',26,'BSD-3-Clause (R8 project; third-party notices inside its LICENSE file, kept in the archive)','r8 classes reduced by R8 itself to what com.android.tools.r8.D8 reaches (tools/d8-keep.txt, no renaming); D8 min-api26; LICENSE and version file kept',lambda n:n in('LICENSE','r8-version.properties'),shrink='d8-keep.txt')
build(PAGE,'LibPage.java',lambda n:n.startswith('org/jsoup/'),'page.jar',24,'MIT (jsoup); Apache-2.0 (Readability4J, Kotlin standard library); MIT (SLF4J API)','jsoup, Readability4J 1.0.8, kotlin-stdlib 1.3.72 and slf4j-api 1.7.25 classes unchanged plus own bridge com.bananalab.tools.LibPage; D8 min-api24; its character tables and licence kept',lambda n:n=='META-INF/LICENSE',resources=lambda n:n.startswith('org/jsoup/') and not n.endswith('.class') and not n.endswith('/'),more=(READER,KOTLIN,SLF4J))
build(COMPILER,'LibCompiler.java',lambda n:n.startswith('org/eclipse/jdt/') and not n.startswith('org/eclipse/jdt/internal/antadapter/'),'compiler16.jar',26,'EPL-2.0 (Eclipse Compiler for Java; about.html kept in the archive)','ecj 3.26.0 classes unchanged (Ant adapter left out) plus own bridge com.bananalab.tools.LibCompiler; D8 min-api26; its message and parser tables kept',lambda n:n=='about.html',resources=lambda n:n.startswith('org/eclipse/jdt/') and not n.endswith('.class') and not n.endswith('/') and 'antadapter' not in n)
build(RHINO,'LibMath.java',lambda n:n.startswith('org/mozilla/') and not n.startswith('org/mozilla/javascript/tools/'),'math.jar',23,'MPL-2.0 (Rhino, Mozilla; LICENSE.txt and NOTICE.txt kept in the archive)','rhino 1.7.15 classes unchanged (its desktop tools left out) plus own bridge com.bananalab.tools.LibMath; D8 min-api23; its message tables and licence kept',lambda n:n in('META-INF/LICENSE.txt','META-INF/NOTICE.txt'),resources=lambda n:n.startswith('org/mozilla/javascript/resources/') and n.endswith('.properties'))
build(XZ,None,lambda n:n.startswith('org/tukaani/xz/'),'xz.jar',23,'Public domain (XZ for Java, Lasse Collin and Igor Pavlov)','xz 1.9 classes unchanged; D8 min-api23')
# Declarations the newer compiler must be able to name and Android's converter replaces (own source in tools/libs-src/stubs16, no JDK code).
with tempfile.TemporaryDirectory() as tmp:
 src=sorted(str(f) for f in (root/'tools/libs-src/stubs16').rglob('*.java'));subprocess.run(['java','-jar',os.environ['ECJ_JAR'],'-8','-nowarn','-encoding','UTF-8','-bootclasspath',str(api),'-d',tmp]+src,check=True)
 out=root/'assets/java-tools/stubs16.jar'
 with zipfile.ZipFile(out,'w',zipfile.ZIP_STORED) as z:
  for f in sorted(Path(tmp).rglob('*.class')):z.writestr(zipfile.ZipInfo(f.relative_to(tmp).as_posix(),(1980,1,1,0,0,0)),f.read_bytes())
 (root/'assets/java-tools/stubs16-provenance.json').write_text(json.dumps({'source':'tools/libs-src/stubs16 (own declarations)','license':'same as Banana','sha256':sha(out)}))
 if os.environ.get('LIBS_JVM_OUT'):
  import shutil;shutil.copyfile(out,Path(os.environ['LIBS_JVM_OUT'])/'stubs16.jar')
