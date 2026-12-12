package com.bananalab.lite;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Run the actual JNI bridge on the build host. No Android methods or user data. */
public final class FullNativeCheck {
 public static void main(String[] args)throws Exception{
  if(!OfflineModels.available())throw new AssertionError("Native library unavailable");
  int expected=Integer.parseInt(args[1]);
  if(OfflineModels.PACKS.length!=expected)throw new AssertionError("APK catalog mismatch");
  List<String> failed=new ArrayList<>();
  for(OfflineModels.Pack pack:OfflineModels.PACKS){
   File path=new File(args[0],pack.filename);
   if(!path.isFile())throw new AssertionError("Missing "+pack.id);
   byte[] out=OfflineModels.Native.generate(path.getAbsolutePath().getBytes(StandardCharsets.UTF_8),
    "Reply with one word: hello".getBytes(StandardCharsets.UTF_8),2048,24,2,false);
   if(out==null||new String(out,StandardCharsets.UTF_8).trim().isEmpty())failed.add(pack.id);
   else System.out.println("JNI inference passed: "+pack.id);
  }
  if(!failed.isEmpty())throw new AssertionError("No output: "+failed);
 }
}
