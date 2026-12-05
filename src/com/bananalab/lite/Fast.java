package com.bananalab.lite;
/** The inner loop of the own Transformer in native code (native/fast.cpp, Eigen 3.4.0 vector kernels: NEON on ARM, SSE on x86).
 *  It is only a faster way to do the same sums: when the library does not load, or its answer to a known case is not the expected one,
 *  everything runs in Java as before. The weights are never copied, so training on the device needs no care. */
final class Fast {
 static volatile String state="sin probar";
 static final boolean ready=start();
 /** y (already holding the bias) += x·w, where w has one row per input. 0 when done; a negative number when the shapes are wrong (y is then untouched). */
 static native int linear(float[] x,float[][] w,float[] y);
 private static boolean start(){
  try{String path=System.getProperty("banana.fast");if(path!=null)System.load(path);else System.loadLibrary("bananafast");}catch(Throwable e){state="no cargó ("+e.getClass().getSimpleName()+")";return false;}
  try{int n=37,m=53;float[] x=new float[n],y=new float[m],want=new float[m];float[][] w=new float[n][m];int seed=7;for(int i=0;i<n;i++){seed=seed*1103515245+12345;x[i]=i%3==0?0:((seed>>>8)&1023)/512f-1;for(int j=0;j<m;j++){seed=seed*1103515245+12345;w[i][j]=((seed>>>8)&1023)/512f-1;}}
   for(int j=0;j<m;j++)y[j]=want[j]=j/53f;for(int i=0;i<n;i++)for(int j=0;j<m;j++)want[j]+=x[i]*w[i][j];
   if(linear(x,w,y)!=0){state="cargó pero rechazó la prueba";return false;}for(int j=0;j<m;j++)if(!(Math.abs(y[j]-want[j])<=1e-4f*(1+Math.abs(want[j])))){state="cargó pero la cuenta de prueba no coincide";return false;}
   if(linear(x,new float[n-1][m],y)==0||linear(x,new float[n][m+1],y)==0){state="cargó pero no valida tamaños";return false;}
   state="activo";return true;
  }catch(Throwable e){state="cargó pero falló la prueba ("+e.getClass().getSimpleName()+")";return false;}
 }
}
