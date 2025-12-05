package org.mcscanx.algorithm;

import org.mcscanx.core.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PermutationTest {
    
    private static final double LN_2 = Math.log(2.0);
    
    public static boolean isSignificant(Segment segment, List<ScoreNode> allScores, 
                                      Map<String, Gene> geneMap, SyntenyParameters params) {
        if (segment.getPairIds().isEmpty()) {
            return false;
        }
        
        Gene start1 = segment.getStart1();
        Gene end1 = segment.getEnd1();
        Gene start2 = segment.getStart2();
        Gene end2 = segment.getEnd2();
        
        if (start1 == null || end1 == null || start2 == null || end2 == null) {
            return false;
        }
        
        int s1a = start1.getMid();
        int s1b = end1.getMid();
        int s2a = start2.getMid();
        int s2b = end2.getMid();
        
        int m = segment.getPairIds().size();
        
        int N = 0;
        for (ScoreNode score : allScores) {
            if (score.getXMid() >= s1a && score.getXMid() <= s1b && 
                score.getYMid() >= s2a && score.getYMid() <= s2b) {
                N++;
            }
        }
        
        double summation = 0.0;
        if (m > 1) {
            int[] pos1 = new int[m];
            int[] pos2 = new int[m];
            
            for (int i = 0; i < m; i++) {
                int pairId = segment.getPairIds().get(i);
                ScoreNode scoreNode = findScoreNodeByPairId(allScores, pairId);
                if (scoreNode != null) {
                    Gene gene1 = geneMap.get(scoreNode.getGene1());
                    Gene gene2 = geneMap.get(scoreNode.getGene2());
                    pos1[i] = gene1.getMid();
                    pos2[i] = gene2.getMid();
                }
            }
            
            for (int i = 1; i < m; i++) {
                double l1 = Math.abs(pos1[i] - pos1[i-1]);
                double l2 = Math.abs(pos2[i] - pos2[i-1]);
                
                if (l1 > 0 && l2 > 0) {
                    summation += Math.log(l1) + Math.log(l2);
                }
            }
        }
        
        int L1 = Math.abs(s1b - s1a);
        int L2 = Math.abs(s2b - s2a);
        
        if (L1 <= 0 || L2 <= 0) {
            return false;
        }
        
        double eValue = Math.exp(LN_2 + lnPermutation(N, m) + 
                               summation - (m - 1) * (Math.log(L1) + Math.log(L2)));
        
        segment.setEValue(eValue);
        
        return eValue < params.getEValue();
    }
    
    // Optimization: Use HashMap to cache PairId to ScoreNode mapping
    private static Map<Integer, ScoreNode> scoreNodeCache = new HashMap<>();
    
    private static ScoreNode findScoreNodeByPairId(List<ScoreNode> scores, int pairId) {
        // Build cache on first call
        if (scoreNodeCache.isEmpty()) {
            for (ScoreNode score : scores) {
                scoreNodeCache.put(score.getPairId(), score);
            }
        }
        return scoreNodeCache.get(pairId);
    }
    
    // Static method to clear cache
    public static void clearCache() {
        scoreNodeCache.clear();
    }
    
    private static double lnPermutation(int n, int m) {
        // Key fix: Use correct permutation formula P(n,r) = n!/(n-r)!, not combination formula
        // C++: return ln_fact(n) - ln_fact(n-r);
        if (m > n || m <= 0 || n < 0) {
            return 0.0; // Consistent with C++ behavior: if (r > n || r <= 0) return 0;
        }
        if (m == 0) {
            return 0.0;
        }
        
        return lnFactorial(n) - lnFactorial(n - m);
    }
    
    private static double lnFactorial(int x) {
        if (x < 12) {
            return Math.log(factorial(x));
        } else {
            double dx = x;
            double invx = 1.0 / dx;
            double invx2 = invx * invx;
            double invx3 = invx2 * invx;
            double invx5 = invx3 * invx2;
            double invx7 = invx5 * invx2;
            
            double sum = (dx + 0.5) * Math.log(dx) - dx;
            sum += Math.log(2 * Math.PI) / 2.0;
            sum += (invx / 12.0) - (invx3 / 360.0);
            sum += (invx5 / 1260.0) - (invx7 / 1680.0);
            
            return sum;
        }
    }
    
    private static double factorial(int x) {
        double result = 1.0;
        while (x > 1) {
            result *= x--;
        }
        return result;
    }
}