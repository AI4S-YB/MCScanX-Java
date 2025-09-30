package org.mcscanx.core;

import org.junit.Test;
import static org.junit.Assert.*;

public class BlastRecordTest {
    
    @Test
    public void testBlastRecordCreation() {
        BlastRecord record = new BlastRecord("AT1G01010", "AT1G01020", 150.5);
        
        assertEquals("AT1G01010", record.getGene1());
        assertEquals("AT1G01020", record.getGene2());
        assertEquals(150.5, record.getScore(), 0.001);
    }
    
    @Test
    public void testBlastRecordFullConstructor() {
        BlastRecord record = new BlastRecord("AT1G01010", "AT1G01020", "at1&at1", 1, 0, 150.5);
        
        assertEquals("AT1G01010", record.getGene1());
        assertEquals("AT1G01020", record.getGene2());
        assertEquals("at1&at1", record.getMolPair());
        assertEquals(1, record.getPairId());
        assertEquals(0, record.getNode());
        assertEquals(150.5, record.getScore(), 0.001);
    }
    
    @Test
    public void testSettersAndGetters() {
        BlastRecord record = new BlastRecord();
        
        record.setGene1("gene1");
        record.setGene2("gene2");
        record.setMolPair("chr1&chr2");
        record.setPairId(42);
        record.setNode(5);
        record.setScore(200.0);
        
        assertEquals("gene1", record.getGene1());
        assertEquals("gene2", record.getGene2());
        assertEquals("chr1&chr2", record.getMolPair());
        assertEquals(42, record.getPairId());
        assertEquals(5, record.getNode());
        assertEquals(200.0, record.getScore(), 0.001);
    }
    
    @Test
    public void testToString() {
        BlastRecord record = new BlastRecord("AT1G01010", "AT1G01020", 150.5);
        
        String expected = "BlastRecord{gene1='AT1G01010', gene2='AT1G01020', score=150.50}";
        assertEquals(expected, record.toString());
    }
}