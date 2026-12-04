package java.lang.invoke;
/** Declaration only, so that the compiler can name what Android's converter replaces: no code of the JDK is copied. */
public final class LambdaMetafactory {
 private LambdaMetafactory(){}
 public static CallSite metafactory(MethodHandles.Lookup caller,String name,MethodType type,MethodType samType,MethodHandle impl,MethodType instantiated)throws LambdaConversionException{throw new UnsupportedOperationException();}
 public static CallSite altMetafactory(MethodHandles.Lookup caller,String name,MethodType type,Object... args)throws LambdaConversionException{throw new UnsupportedOperationException();}
}
