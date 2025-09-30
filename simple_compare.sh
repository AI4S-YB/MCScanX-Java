#!/bin/bash

echo "=== MCScanX Java Implementation Test Results ==="
echo

# Count segments in original file
if [ -f "program/MCScanX-master/data/at.collinearity" ]; then
    orig_segments=$(grep -c "^## Alignment" program/MCScanX-master/data/at.collinearity)
    echo "Original C++ segments: $orig_segments"
else
    echo "Original file not found"
fi

# Count segments in Java file
if [ -f "test_comparison/java/at.collinearity" ]; then
    java_segments=$(grep -c "^## Alignment" test_comparison/java/at.collinearity)
    echo "Java implementation segments: $java_segments"
    
    # Show first few segments
    echo
    echo "=== Java Output (first 15 lines) ==="
    head -15 test_comparison/java/at.collinearity
else
    echo "Java collinearity file not found"
fi

echo
echo "=== Original Output (first 15 lines) ==="
head -15 program/MCScanX-master/data/at.collinearity

echo
echo "=== File Sizes ==="
if [ -f "program/MCScanX-master/data/at.collinearity" ]; then
    echo "Original: $(wc -l < program/MCScanX-master/data/at.collinearity) lines"
fi
if [ -f "test_comparison/java/at.collinearity" ]; then
    echo "Java: $(wc -l < test_comparison/java/at.collinearity) lines"
fi