package org.mcscanx.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Gene implements Comparable<Gene> {
    private List<Integer> cursor;
    private String name;
    private String mol;
    private int mid;
    private int geneId;
    
    public Gene() {
        this.cursor = new ArrayList<>();
    }
    
    public Gene(String name, String mol, int mid) {
        this();
        this.name = name;
        this.mol = mol;
        this.mid = mid;
    }
    
    public Gene(String name, String mol, int mid, int geneId) {
        this(name, mol, mid);
        this.geneId = geneId;
    }
    
    public List<Integer> getCursor() { return cursor; }
    public void setCursor(List<Integer> cursor) { this.cursor = cursor; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getMol() { return mol; }
    public void setMol(String mol) { this.mol = mol; }
    
    public int getMid() { return mid; }
    public void setMid(int mid) { this.mid = mid; }
    
    public int getGeneId() { return geneId; }
    public void setGeneId(int geneId) { this.geneId = geneId; }
    
    @Override
    public int compareTo(Gene other) {
        if (!this.mol.equals(other.mol)) {
            return this.mol.compareTo(other.mol);
        }
        if (this.mid != other.mid) {
            return Integer.compare(this.mid, other.mid);
        }
        return this.name.compareTo(other.name);
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Gene gene = (Gene) obj;
        return mid == gene.mid && 
               geneId == gene.geneId && 
               Objects.equals(name, gene.name) && 
               Objects.equals(mol, gene.mol);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(name, mol, mid, geneId);
    }
    
    @Override
    public String toString() {
        return String.format("Gene{name='%s', mol='%s', mid=%d, geneId=%d}", 
                           name, mol, mid, geneId);
    }
}