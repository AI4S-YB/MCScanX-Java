package org.mcscanx.core;

import java.util.ArrayList;
import java.util.List;

public class Segment {
    private List<Integer> pairIds;
    private int index;
    private Gene start1;
    private Gene end1;
    private Gene start2;
    private Gene end2;
    private double score;
    private double eValue;
    private String molPair;
    private boolean sameStrand;
    
    public Segment() {
        this.pairIds = new ArrayList<>();
    }
    
    public Segment(Gene start1, Gene end1, Gene start2, Gene end2) {
        this();
        this.start1 = start1;
        this.end1 = end1;
        this.start2 = start2;
        this.end2 = end2;
    }
    
    public List<Integer> getPairIds() { return pairIds; }
    public void setPairIds(List<Integer> pairIds) { this.pairIds = pairIds; }
    
    public int getIndex() { return index; }
    public void setIndex(int index) { this.index = index; }
    
    public Gene getStart1() { return start1; }
    public void setStart1(Gene start1) { this.start1 = start1; }
    
    public Gene getEnd1() { return end1; }
    public void setEnd1(Gene end1) { this.end1 = end1; }
    
    public Gene getStart2() { return start2; }
    public void setStart2(Gene start2) { this.start2 = start2; }
    
    public Gene getEnd2() { return end2; }
    public void setEnd2(Gene end2) { this.end2 = end2; }
    
    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
    
    public double getEValue() { return eValue; }
    public void setEValue(double eValue) { this.eValue = eValue; }
    
    public String getMolPair() { return molPair; }
    public void setMolPair(String molPair) { this.molPair = molPair; }
    
    public boolean isSameStrand() { return sameStrand; }
    public void setSameStrand(boolean sameStrand) { this.sameStrand = sameStrand; }
    
    public int size() { return pairIds.size(); }
    
    @Override
    public String toString() {
        return String.format("Segment{index=%d, size=%d, score=%.2f, molPair='%s'}", 
                           index, size(), score, molPair);
    }
}