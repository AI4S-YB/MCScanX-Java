package org.mcscanx.core;

public class SyntenyParameters {
    public static final int DEFAULT_MATCH_SCORE = 50;
    public static final int DEFAULT_MATCH_SIZE = 5;
    public static final int DEFAULT_GAP_PENALTY = -1;
    public static final int DEFAULT_GAP_SIZE = 100;
    public static final int DEFAULT_OVERLAP_WINDOW = 5;
    public static final int DEFAULT_UNIT_DIST = 10000;
    public static final int DEFAULT_MAX_GAPS = 25; // 确保与C++ dup_classifier.cc中的设置一致
    public static final double DEFAULT_E_VALUE = 1e-05; // 修正：确保与原程序一致
    public static final int DEFAULT_EXTENSION_DIST = 1000;
    public static final int DEFAULT_CUTOFF_SCORE = DEFAULT_MATCH_SCORE * DEFAULT_MATCH_SIZE; // 修正：C++使用MATCH_SCORE*MATCH_SIZE=250分
    public static final int DEFAULT_N_PROXIMAL = 10;
    
    private int matchScore = DEFAULT_MATCH_SCORE;
    private int matchSize = DEFAULT_MATCH_SIZE;
    private int gapPenalty = DEFAULT_GAP_PENALTY;
    private int gapSize = DEFAULT_GAP_SIZE;
    private int overlapWindow = DEFAULT_OVERLAP_WINDOW;
    private int unitDist = DEFAULT_UNIT_DIST;
    private int maxGaps = DEFAULT_MAX_GAPS;
    private double eValue = DEFAULT_E_VALUE;
    private int extensionDist = DEFAULT_EXTENSION_DIST;
    private int cutoffScore = DEFAULT_CUTOFF_SCORE;
    private int nProximal = DEFAULT_N_PROXIMAL;
    private String pivot = "";
    private int inSynteny = 0;
    
    public SyntenyParameters() {}
    
    public int getMatchScore() { return matchScore; }
    public void setMatchScore(int matchScore) { this.matchScore = matchScore; }
    
    public int getMatchSize() { return matchSize; }
    public void setMatchSize(int matchSize) { this.matchSize = matchSize; }
    
    public int getGapPenalty() { return gapPenalty; }
    public void setGapPenalty(int gapPenalty) { this.gapPenalty = gapPenalty; }
    
    public int getGapSize() { return gapSize; }
    public void setGapSize(int gapSize) { this.gapSize = gapSize; }
    
    public int getOverlapWindow() { return overlapWindow; }
    public void setOverlapWindow(int overlapWindow) { this.overlapWindow = overlapWindow; }
    
    public int getUnitDist() { return unitDist; }
    public void setUnitDist(int unitDist) { this.unitDist = unitDist; }
    
    public int getMaxGaps() { return maxGaps; }
    public void setMaxGaps(int maxGaps) { this.maxGaps = maxGaps; }
    
    public double getEValue() { return eValue; }
    public void setEValue(double eValue) { this.eValue = eValue; }
    
    public int getExtensionDist() { return extensionDist; }
    public void setExtensionDist(int extensionDist) { this.extensionDist = extensionDist; }
    
    public int getCutoffScore() { return cutoffScore; }
    public void setCutoffScore(int cutoffScore) { this.cutoffScore = cutoffScore; }
    
    public int getNProximal() { return nProximal; }
    public void setNProximal(int nProximal) { this.nProximal = nProximal; }
    
    public String getPivot() { return pivot; }
    public void setPivot(String pivot) { this.pivot = pivot; }
    
    public int getInSynteny() { return inSynteny; }
    public void setInSynteny(int inSynteny) { this.inSynteny = inSynteny; }
    
    @Override
    public String toString() {
        return String.format("SyntenyParameters{matchScore=%d, matchSize=%d, gapPenalty=%d, eValue=%.2e}", 
                           matchScore, matchSize, gapPenalty, eValue);
    }
}