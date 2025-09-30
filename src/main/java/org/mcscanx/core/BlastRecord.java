package org.mcscanx.core;

public class BlastRecord {
    private String gene1;
    private String gene2;
    private String molPair;
    private int pairId;
    private int node;
    private double score;
    
    public BlastRecord() {}
    
    public BlastRecord(String gene1, String gene2, double score) {
        this.gene1 = gene1;
        this.gene2 = gene2;
        this.score = score;
    }
    
    public BlastRecord(String gene1, String gene2, String molPair, int pairId, int node, double score) {
        this.gene1 = gene1;
        this.gene2 = gene2;
        this.molPair = molPair;
        this.pairId = pairId;
        this.node = node;
        this.score = score;
    }
    
    public String getGene1() { return gene1; }
    public void setGene1(String gene1) { this.gene1 = gene1; }
    
    public String getGene2() { return gene2; }
    public void setGene2(String gene2) { this.gene2 = gene2; }
    
    public String getMolPair() { return molPair; }
    public void setMolPair(String molPair) { this.molPair = molPair; }
    
    public int getPairId() { return pairId; }
    public void setPairId(int pairId) { this.pairId = pairId; }
    
    public int getNode() { return node; }
    public void setNode(int node) { this.node = node; }
    
    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
    
    @Override
    public String toString() {
        return String.format("BlastRecord{gene1='%s', gene2='%s', score=%.2f}", 
                           gene1, gene2, score);
    }
}