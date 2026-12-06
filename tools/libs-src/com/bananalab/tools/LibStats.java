package com.bananalab.tools;
import org.hipparchus.distribution.continuous.NormalDistribution;
import org.hipparchus.distribution.discrete.BinomialDistribution;
import org.hipparchus.distribution.discrete.PoissonDistribution;
import org.hipparchus.stat.StatUtils;
import org.hipparchus.stat.correlation.SpearmansCorrelation;
import org.hipparchus.stat.descriptive.DescriptiveStatistics;
import org.hipparchus.stat.inference.TTest;
import org.hipparchus.stat.regression.SimpleRegression;
/** Own bridge to Hipparchus (Apache-2.0), a library of numerical methods: lists of numbers in, statistics out as «name=value» lines. Formulas, not a model. */
public final class LibStats{
 static double[] list(String s){String t=s.trim();if(t.isEmpty())return new double[0];String[] p=t.split(" +");double[] out=new double[p.length];for(int i=0;i<p.length;i++)out[i]=Double.parseDouble(p[i]);return out;}
 static void put(StringBuilder out,String name,double value){out.append(name).append('=').append(value).append('\n');}
 /** op: describe (a = values) · pair (a = x values, b = y values) · ttest (two samples) · ttest1 (a = sample, b = expected mean) · normal (a = «mean deviation low high», NaN for an open side) · normalinv (a = «mean deviation probability») · binomial (a = «trials probability successes») · poisson (a = «mean count»). A text that starts with "!" when it cannot be done. */
 public static String run(String op,String a,String b){try{StringBuilder out=new StringBuilder();double[] x=list(a),y=b==null?new double[0]:list(b);
  if(op.equals("describe")){if(x.length==0)return "!empty";DescriptiveStatistics d=new DescriptiveStatistics();for(double v:x)d.addValue(v);put(out,"n",x.length);put(out,"sum",d.getSum());put(out,"mean",d.getMean());put(out,"median",d.getPercentile(50));put(out,"min",d.getMin());put(out,"max",d.getMax());
   if(x.length>1){put(out,"deviation",d.getStandardDeviation());put(out,"variance",d.getVariance());put(out,"popdeviation",Math.sqrt(d.getPopulationVariance()));put(out,"q1",d.getPercentile(25));put(out,"q3",d.getPercentile(75));}
   double[] mode=StatUtils.mode(x);if(mode.length<x.length&&mode.length<=3){StringBuilder m=new StringBuilder();for(double v:mode)m.append(m.length()>0?" ":"").append(v);out.append("mode=").append(m).append('\n');}return out.toString();}
  if(op.equals("pair")){if(x.length!=y.length)return "!length";if(x.length<3)return "!few";SimpleRegression r=new SimpleRegression();for(int i=0;i<x.length;i++)r.addData(x[i],y[i]);put(out,"n",x.length);put(out,"slope",r.getSlope());put(out,"intercept",r.getIntercept());put(out,"r",r.getR());put(out,"r2",r.getRSquare());put(out,"p",r.getSignificance());put(out,"spearman",new SpearmansCorrelation().correlation(x,y));return out.toString();}
  if(op.equals("ttest")){if(x.length<2||y.length<2)return "!few";TTest t=new TTest();put(out,"t",t.t(x,y));put(out,"p",t.tTest(x,y));put(out,"mean1",StatUtils.mean(x));put(out,"mean2",StatUtils.mean(y));return out.toString();}
  if(op.equals("ttest1")){if(x.length<2||y.length!=1)return "!few";TTest t=new TTest();put(out,"t",t.t(y[0],x));put(out,"p",t.tTest(y[0],x));put(out,"mean1",StatUtils.mean(x));return out.toString();}
  if(op.equals("normal")){if(x.length!=4||!(x[1]>0))return "!bad";NormalDistribution n=new NormalDistribution(x[0],x[1]);double low=Double.isNaN(x[2])?0:n.cumulativeProbability(x[2]),high=Double.isNaN(x[3])?1:n.cumulativeProbability(x[3]);put(out,"p",Math.max(0,high-low));return out.toString();}
  if(op.equals("normalinv")){if(x.length!=3||!(x[1]>0)||!(x[2]>0&&x[2]<1))return "!bad";put(out,"x",new NormalDistribution(x[0],x[1]).inverseCumulativeProbability(x[2]));return out.toString();}
  if(op.equals("binomial")){if(x.length!=3||x[0]<1||x[0]>1000000||x[0]!=Math.rint(x[0])||x[2]!=Math.rint(x[2])||x[1]<0||x[1]>1||x[2]<0||x[2]>x[0])return "!bad";BinomialDistribution d=new BinomialDistribution((int)x[0],x[1]);int k=(int)x[2];put(out,"exact",d.probability(k));put(out,"atmost",d.cumulativeProbability(k));put(out,"atleast",k==0?1:1-d.cumulativeProbability(k-1));put(out,"mean",d.getNumericalMean());return out.toString();}
  if(op.equals("poisson")){if(x.length!=2||!(x[0]>0)||x[1]<0||x[1]!=Math.rint(x[1])||x[1]>1000000)return "!bad";PoissonDistribution d=new PoissonDistribution(x[0]);int k=(int)x[1];put(out,"exact",d.probability(k));put(out,"atmost",d.cumulativeProbability(k));put(out,"atleast",k==0?1:1-d.cumulativeProbability(k-1));return out.toString();}
  return "!op";}catch(Throwable e){return "!"+e;}}
}
