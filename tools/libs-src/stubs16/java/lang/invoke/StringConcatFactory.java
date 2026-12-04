package java.lang.invoke;
/** Declaration only, so that the compiler can name what Android's converter replaces: no code of the JDK is copied. */
public final class StringConcatFactory {
 private StringConcatFactory(){}
 public static CallSite makeConcat(MethodHandles.Lookup lookup,String name,MethodType type)throws StringConcatException{throw new UnsupportedOperationException();}
 public static CallSite makeConcatWithConstants(MethodHandles.Lookup lookup,String name,MethodType type,String recipe,Object... constants)throws StringConcatException{throw new UnsupportedOperationException();}
}
