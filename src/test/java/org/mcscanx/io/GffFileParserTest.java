package org.mcscanx.io;

import org.junit.Test;
import org.junit.Before;
import org.junit.After;
import org.mcscanx.core.Gene;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

public class GffFileParserTest {
    
    private File tempGffFile;
    
    @Before
    public void setUp() throws IOException {
        tempGffFile = File.createTempFile("test", ".gff");
        
        try (FileWriter writer = new FileWriter(tempGffFile)) {
            writer.write("at1\tAT1G01010\t3631\t5899\n");
            writer.write("at1\tAT1G01020\t5928\t8737\n");
            writer.write("at1\tAT1G01030\t11649\t13714\n");
            writer.write("at2\tAT2G01010\t1000\t3000\n");
            writer.write("at2\tAT2G01020\t4000\t6000\n");
        }
    }
    
    @After
    public void tearDown() {
        if (tempGffFile != null && tempGffFile.exists()) {
            tempGffFile.delete();
        }
    }
    
    @Test
    public void testParseGffFile() throws IOException {
        Map<String, Gene> geneMap = GffFileParser.parseGffFile(tempGffFile.getAbsolutePath());
        
        assertEquals(5, geneMap.size());
        
        Gene gene1 = geneMap.get("AT1G01010");
        assertNotNull(gene1);
        assertEquals("AT1G01010", gene1.getName());
        assertEquals("at1", gene1.getMol());
        assertEquals(4765, gene1.getMid()); // (3631 + 5899) / 2
        
        Gene gene2 = geneMap.get("AT2G01010");
        assertNotNull(gene2);
        assertEquals("AT2G01010", gene2.getName());
        assertEquals("at2", gene2.getMol());
        assertEquals(2000, gene2.getMid()); // (1000 + 3000) / 2
    }
    
    @Test
    public void testGeneIdAssignment() throws IOException {
        Map<String, Gene> geneMap = GffFileParser.parseGffFile(tempGffFile.getAbsolutePath());
        
        Gene gene1 = geneMap.get("AT1G01010");
        Gene gene2 = geneMap.get("AT1G01020");
        Gene gene3 = geneMap.get("AT1G01030");
        
        assertTrue(gene1.getGeneId() < gene2.getGeneId());
        assertTrue(gene2.getGeneId() < gene3.getGeneId());
    }
    
    @Test
    public void testGetAllGenes() throws IOException {
        Map<String, Gene> geneMap = GffFileParser.parseGffFile(tempGffFile.getAbsolutePath());
        Set<Gene> allGenes = GffFileParser.getAllGenes(geneMap);
        
        assertEquals(5, allGenes.size());
        
        Gene[] geneArray = allGenes.toArray(new Gene[0]);
        assertTrue(geneArray[0].compareTo(geneArray[1]) <= 0);
    }
    
    @Test
    public void testGetMoleculePairs() throws IOException {
        Map<String, Gene> geneMap = GffFileParser.parseGffFile(tempGffFile.getAbsolutePath());
        Map<String, Integer> molPairs = GffFileParser.getMoleculePairs(geneMap);
        
        assertTrue(molPairs.containsKey("at1&at1"));
        assertTrue(molPairs.containsKey("at1&at2"));
        assertTrue(molPairs.containsKey("at2&at2"));
        
        assertEquals(3, molPairs.size());
    }
}