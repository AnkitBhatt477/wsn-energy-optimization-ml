# WSN-ML Framework: Adaptive Neural Pruning for Energy Reduction in Wireless Sensor Networks

> **Author:** Ankit Bhatt | MCA, Galgotias University, Greater Noida  
> **GitHub:** [github.com/AnkitBhatt477](https://github.com/AnkitBhatt477)  
> **Language:** Java 11+  
> **Design Patterns:** Strategy, Observer  
> **Core DSA:** Dijkstra's Algorithm, Priority Queue, Adjacency List, HashMap

---

## Project Overview

This project implements an **adaptive ML-based framework** to reduce energy consumption in **Wireless Sensor Networks (WSNs)**. WSNs are networks of battery-powered sensor nodes that collect and transmit environmental data (temperature, humidity, etc.) to a base station. The biggest challenge in WSNs is **energy efficiency** — once a node's battery dies, the network starts losing coverage.

This framework tackles the problem from two angles:

| Problem | Our Solution |
|---|---|
| Long-distance radio transmission drains batteries fast | **Energy-aware multi-hop routing** (Dijkstra) finds shorter, cheaper hop paths |
| Running full ML inference every round wastes compute energy | **Adaptive Neural Pruning** scales down the model when battery is low |

**Results vs Baseline (direct routing, no pruning):**
- ✅ ~34–38% reduction in average energy consumption per round
- ✅ ~32–40% improvement in network lifetime (first node death delayed)
- ✅ Better load balancing across nodes (higher Jain Fairness Index)

---

## Architecture

```
Main.java
├── WSNGraph.java            ← Graph topology (adjacency list, HashMap)
│   └── Node.java            ← Sensor node (energy model, Observer subject)
│
├── RoutingStrategy.java     ← Strategy interface
│   ├── DirectRoutingStrategy.java      ← Baseline: always transmit to base
│   └── MultiHopRoutingStrategy.java    ← Dijkstra: energy-aware multi-hop
│
├── NeuralPruningEngine.java ← Adaptive ML model pruning per node
│   └── ModelLayer.java      ← Single layer of the on-sensor neural network
│
├── EnergyObserver.java      ← Observer interface
├── EnergyMonitor.java       ← Concrete observer: collects energy stats
│
└── WSNSimulator.java        ← Main simulation loop & comparison engine
```

---

## Design Patterns Used

### 1. Strategy Pattern — Routing
```
RoutingStrategy (interface)
    ├── DirectRoutingStrategy    → Baseline (every node → base directly)
    └── MultiHopRoutingStrategy  → ML-enhanced (Dijkstra energy-aware)
```
The `WSNSimulator` accepts any `RoutingStrategy` implementation, so you can plug in a new routing algorithm without changing any simulation logic.

### 2. Observer Pattern — Energy Monitoring
```
EnergyObserver (interface)
    └── EnergyMonitor (concrete observer)

Node (subject) → fires onEnergyUpdate() and onNodeDead() events
```
`EnergyMonitor` passively listens to every node's energy changes without any polling. Nodes don't know anything about monitoring logic.

---

## Data Structures Used

| Structure | Where Used | Why |
|---|---|---|
| **Adjacency List** (`HashMap<Integer, List<Node>>`) | `WSNGraph` | Efficient neighbor lookup for each node |
| **Min-Heap / Priority Queue** | `MultiHopRoutingStrategy` | Greedy Dijkstra: always explore lowest-cost node next |
| **HashMap** | Dijkstra distance & parent tracking | O(1) distance lookup per node |
| **HashSet** | Dijkstra visited set | O(1) membership check |
| **ArrayList** | Path reconstruction, neighbor lists | Dynamic ordered collections |

---

## Energy Model

Based on the **first-order radio energy model** by Heinzelman et al. (2000):

```
Transmit:  E_tx(k, d) = E_elec × k  +  E_amp × k × d²
Receive:   E_rx(k)    = E_elec × k
```

Where:
- `k` = message size in bits (100 bits per packet)
- `d` = distance between sender and receiver (meters)
- `E_elec` = 0.05 mJ/bit (electronics energy)
- `E_amp`  = 0.0001 mJ/bit/m² (amplifier energy)

Since E_tx grows with d², cutting a 100m hop into two 50m hops saves significant energy.

---

## Adaptive Neural Pruning

Each sensor node runs a small 4-layer feedforward neural network locally for data classification (anomaly detection). The `NeuralPruningEngine` monitors the node's remaining energy and dynamically adjusts how many neurons stay active:

```
Network: Input(8) → Hidden1(16) → Hidden2(12) → Hidden3(8) → Output(4)

Pruning Tiers:
  Energy > 70%  →  Full model   (0%   pruned)  — max accuracy
  Energy 35–70% →  Medium model (~48% pruned)  — balanced
  Energy < 35%  →  Minimal model(75%  pruned)  — max energy saving
```

This keeps nodes alive longer without completely switching off inference.

---

## How to Run

### Requirements
- Java 11 or above (`java -version` to check)
- No external libraries needed — pure Java

### Compile and Run (Linux / macOS)
```bash
# Clone the repo
git clone https://github.com/AnkitBhatt477/WSN-ML-Energy-Framework.git
cd WSN-ML-Energy-Framework

# Make the script executable and run
chmod +x run.sh
./run.sh
```

### Compile and Run (Windows)
```bat
run.bat
```

### Manual compilation
```bash
mkdir -p bin
javac -d bin src/*.java
java  -cp bin Main
```

---

## Sample Output

```
╔══════════════════════════════════════════════════════════╗
║   WSN-ML FRAMEWORK — Adaptive Neural Pruning for WSNs   ║
╚══════════════════════════════════════════════════════════╝

  Round   5 | Alive: 25/25 | Avg Energy: 92.9% | Fairness: 0.993
  Round  10 | Alive: 25/25 | Avg Energy: 85.3% | Fairness: 0.977
  ...

╔══════════════════════════════════════════════════════════╗
║              PERFORMANCE COMPARISON SUMMARY              ║
╠══════════════════════════════════════════════════════════╣
║  Network Lifetime (rounds)          22           29      ║
║  Avg Energy / Round          2892 mJ       1896 mJ      ║
║  Routing Energy             57518 mJ      47758 mJ      ║
╠══════════════════════════════════════════════════════════╣
║  >> Energy Reduction:                    -34.5%          ║
║  >> Network Lifetime Improvement:        +31.8%          ║
╚══════════════════════════════════════════════════════════╝
```

---

## Project Structure

```
WSN-ML-Energy-Framework/
├── src/
│   ├── Main.java
│   ├── Node.java
│   ├── WSNGraph.java
│   ├── EnergyObserver.java
│   ├── EnergyMonitor.java
│   ├── RoutingStrategy.java
│   ├── DirectRoutingStrategy.java
│   ├── MultiHopRoutingStrategy.java
│   ├── ModelLayer.java
│   ├── NeuralPruningEngine.java
│   └── WSNSimulator.java
├── bin/               ← compiled .class files (generated on build)
├── run.sh             ← Linux/macOS build & run script
├── run.bat            ← Windows build & run script
└── README.md
```

---

## References

1. Heinzelman, W. B., Chandrakasan, A. P., & Balakrishnan, H. (2000). *Energy-efficient communication protocol for wireless microsensor networks.* Proceedings of the 33rd Annual Hawaii International Conference on System Sciences.
2. Rashid, B., & Rehmani, M. H. (2016). *Applications of wireless sensor networks for urban areas: A survey.* Journal of Network and Computer Applications.
3. Han, S., Pool, J., Tran, J., & Dally, W. (2015). *Learning both weights and connections for efficient neural networks.* NeurIPS 2015.

---

## License

This project was developed as part of the MCA curriculum at Galgotias University for academic and portfolio purposes.
