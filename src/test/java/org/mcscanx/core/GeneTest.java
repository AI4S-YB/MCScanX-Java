package org.mcscanx.core;

import org.junit.Test;
import static org.junit.Assert.*;

public class GeneTest {
    
    @Test
    public void testGeneCreation() {
        Gene gene = new Gene("AT1G01010", "at1", 5000);
        
        assertEquals("AT1G01010", gene.getName());
        assertEquals("at1", gene.getMol());
        assertEquals(5000, gene.getMid());
        assertEquals(0, gene.getGeneId());
    }
    
    @Test
    public void testGeneComparison() {
        Gene gene1 = new Gene("AT1G01010", "at1", 5000);
        Gene gene2 = new Gene("AT1G01020", "at1", 6000);
        Gene gene3 = new Gene("AT2G01010", "at2", 5000);
        
        assertTrue(gene1.compareTo(gene2) < 0);
        assertTrue(gene1.compareTo(gene3) < 0);
        assertTrue(gene2.compareTo(gene3) < 0);
    }
    
    @Test
    public void testGeneEquality() {
        Gene gene1 = new Gene("AT1G01010", "at1", 5000);
        gene1.setGeneId(1);
        
        Gene gene2 = new Gene("AT1G01010", "at1", 5000);
        gene2.setGeneId(1);
        
        assertEquals(gene1, gene2);
        assertEquals(gene1.hashCode(), gene2.hashCode());
    }
    
    @Test
    public void testToString() {
        Gene gene = new Gene("AT1G01010", "at1", 5000);
        gene.setGeneId(42);
        
        String expected = "Gene{name='AT1G01010', mol='at1', mid=5000, geneId=42}";
        assertEquals(expected, gene.toString());
    }
}