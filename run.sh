#!/bin/bash
# ============================================================
#  WSN-ML Framework — Build & Run Script (Linux / macOS)
#  Author: Ankit Bhatt | MCA, Galgotias University
# ============================================================

echo ""
echo "  WSN-ML Framework — Build & Run"
echo "  ================================"

# Check Java is installed
if ! command -v java &> /dev/null; then
    echo "  [ERROR] Java not found. Please install Java 11+ and try again."
    echo "  Linux:  sudo apt install default-jdk"
    echo "  macOS:  brew install openjdk@17"
    exit 1
fi

echo "  Java version: $(java -version 2>&1 | head -1)"
echo ""

# Create bin directory if it doesn't exist
mkdir -p bin

# Compile all source files
echo "  [1/2] Compiling source files..."
if javac -d bin src/*.java; then
    echo "        Compilation successful."
else
    echo "  [ERROR] Compilation failed. Please check the source files."
    exit 1
fi

echo ""
echo "  [2/2] Running simulation..."
echo ""

# Run the main class
java -cp bin Main

echo ""
echo "  Simulation complete."
