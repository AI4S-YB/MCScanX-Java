package org.mcscanx.core;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class ScoreNode implements Comparable<ScoreNode> {
    
    // Optimization: Object pool to reduce GC pressure
    private static final BlockingQueue<ScoreNode> pool = new ArrayBlockingQueue<>(10000);
    
    public static ScoreNode acquire() {
        ScoreNode node = pool.poll();
        if (node == null) {
            node = new ScoreNode();
        }
        return node;
    }
    
    public static void release(ScoreNode node) {
        if (node != null) {
            node.reset();
            pool.offer(node);
        }
    }
    
    private void reset() {
        this.pairId = 0;
        this.x = 0;
        this.y = 0;
        this.xMid = 0;
        this.yMid = 0;
        this.score = 0.0f;
        this.eValue = 0.0;
        this.gene1 = null;
        this.gene2 = null;
    }
    private int pairId;
    private int x;
    private int y;
    private int xMid;
    private int yMid;
    private float score;
    private double eValue; // Add E-value field for filtering
    private String gene1;
    private String gene2;
    
    public ScoreNode() {}
    
    public ScoreNode(int pairId, int x, int y, float score, String gene1, String gene2) {
        this.pairId = pairId;
        this.x = x;
        this.y = y;
        this.score = score;
        this.gene1 = gene1;
        this.gene2 = gene2;
    }
    
    public int getPairId() { return pairId; }
    public void setPairId(int pairId) { this.pairId = pairId; }
    
    public int getX() { return x; }
    public void setX(int x) { this.x = x; }
    
    public int getY() { return y; }
    public void setY(int y) { this.y = y; }
    
    public int getXMid() { return xMid; }
    public void setXMid(int xMid) { this.xMid = xMid; }
    
    public int getYMid() { return yMid; }
    public void setYMid(int yMid) { this.yMid = yMid; }
    
    public float getScore() { return score; }
    public void setScore(float score) { this.score = score; }
    
    public String getGene1() { return gene1; }
    public void setGene1(String gene1) { this.gene1 = gene1; }
    
    public String getGene2() { return gene2; }
    public void setGene2(String gene2) { this.gene2 = gene2; }
    
    public double getEValue() { return eValue; }
    public void setEValue(double eValue) { this.eValue = eValue; }
    
    @Override
    public int compareTo(ScoreNode other) {
        if (this.x != other.x) {
            return Integer.compare(this.x, other.x);
        }
        return Integer.compare(this.y, other.y);
    }
    
    @Override
    public String toString() {
        return String.format("ScoreNode{pairId=%d, x=%d, y=%d, score=%.2f, genes=%s-%s}", 
                           pairId, x, y, score, gene1, gene2);
    }
}