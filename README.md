# WaterNet

A Java Swing desktop application that lets you design a water distribution network, simulate hydraulic flow through it, and run emergency scenarios to find alternative supply routes when pipes fail.

---

## How to Run

```
.\compile.bat
```

This compiles all source files and launches the application immediately. Requires Java 17 or later.

---

## Features

### Network Editor
Build a pipe network visually on a canvas. You can:
- Place different types of nodes by selecting a tool from the toolbar and clicking anywhere on the canvas
- Connect nodes with pipes using the **Add Pipe** tool (click source node, then target node)
- Drag nodes to reposition them
- Select any node or pipe to edit its properties in the right panel
- Delete selected elements with the **Delete** key or the **✕ Delete** tool

### Flow Simulation
Click **▶ Simulate** to run a hydraulic simulation across the network. The simulation updates every 250ms and shows:
- **Pressure** at each node (in kPa)
- **Flow rate** through each pipe (in L/s) with direction arrows
- **Demand satisfaction** at each consumer (as a percentage)

Water flows from high pressure to low pressure simultaneously through all available pipes, which is how real water networks behave. When supply is limited, consumers with a higher **priority** receive more water first.

### Emergency Scenario
Click **⚠ Emergency** to enter emergency mode. In this mode:
- Click any pipe to mark it as **failed** (shown in red with ✕ marks)
- The system immediately runs Dijkstra's shortest-path algorithm on the remaining network
- **Green dashed lines** show the shortest alternative route from a reservoir to each consumer
- Consumers with **no alternative route** are highlighted with a red ring and labelled "NO SUPPLY"
- The right panel lists all affected consumers and their alternative paths
- Click additional pipes to simulate multiple simultaneous failures
- Click **✕ Clear Failures** to reset the emergency state

---

## Node Types

| Node | Colour | Description |
|------|--------|-------------|
| Reservoir | Blue | Water source. Has a capacity, current level, and supply rate. |
| Junction | Grey | Connection point. Splits or merges flow with no consumption. |
| Residential | Green | Consumer representing a house. Default demand: 5 L/s. |
| Industrial | Orange | Consumer representing a factory. Default demand: 20 L/s. |
| Commercial | Purple | Consumer representing a commercial building. Default demand: 10 L/s. |

---

## Properties Panel

Selecting a node or pipe opens its properties in the right panel.

**All nodes:**
- **Name** — editable label shown on the canvas
- **Priority (1–10)** — determines water allocation when supply is limited. Higher priority nodes pull water harder and are preferred by the emergency router when paths are equal in length.

**Reservoir:**
- Capacity (L), current level (L), supply rate (L/s)

**Consumer:**
- Demand (L/s) — how much water the node requires per second

**Pipe:**
- Diameter (cm) — affects flow conductance (wider = more flow)
- Mark as leaking — flags the pipe visually in red

Press **Apply Changes** to save edits to numeric fields. Priority takes effect immediately without pressing Apply.

---

## How the Simulation Works

The simulator uses a **Gauss-Seidel pressure relaxation** method:

1. Reservoirs are set to a fixed pressure based on their fill level (up to 100 kPa)
2. All other nodes start at 50 kPa
3. Over 180 iterations, each non-reservoir node's pressure is updated to the conductance-weighted average of its neighbours, minus a sink term for consumers
4. Consumer sink strength is scaled by priority — a priority-10 consumer pulls 2.35× harder than a priority-1 consumer
5. After convergence, pipe flow rates are calculated from the pressure difference across each pipe
6. Consumer satisfaction is calculated from the total inflow they actually receive vs. their demand

Pipe conductance is proportional to `diameter² / length`, which is a simplified form of the Darcy–Weisbach equation.

---

## How the Emergency Router Works

The emergency router uses **Dijkstra's algorithm** with pipe length as the edge weight:

1. When a pipe is marked as failed, it is excluded from the graph
2. For each consumer, the algorithm finds the shortest path (by total pipe length) from any reservoir to that consumer, using only the remaining pipes
3. If no path exists, the consumer is marked as critical (no supply)
4. When two paths have equal length, the algorithm prefers paths through higher-priority nodes (used as a tiebreaker via a small epsilon)

---

## Project Structure

```
WaterNet/
├── compile.bat                        Compile and run
├── src/
│   └── com/waterdist/
│       ├── Main.java                  Entry point
│       ├── model/
│       │   ├── Node.java              Abstract base class for all nodes
│       │   ├── Reservoir.java         Water source node
│       │   ├── Junction.java          Intermediate connection node
│       │   ├── Consumer.java          End-user node (residential/industrial/commercial)
│       │   ├── Pipe.java              Connection between two nodes
│       │   ├── WaterNetwork.java      Graph structure managing nodes and pipes
│       │   ├── FlowSimulator.java     Hydraulic pressure relaxation solver
│       │   └── PathFinder.java        Dijkstra shortest-path for emergency routing
│       └── ui/
│           ├── MainFrame.java         Main window, menu bar, toolbar
│           ├── NetworkPanel.java      Canvas: drawing, mouse interaction, simulation
│           ├── ControlPanel.java      Right sidebar: statistics and properties
│           ├── StatusBar.java         Bottom bar: status, node/pipe count, sim state
│           └── ToolMode.java          Enum of available editor tools
└── out/                               Compiled .class files
```

---

## OOP Concepts Used

- **Inheritance** — `Reservoir`, `Junction`, and `Consumer` all extend the abstract `Node` class
- **Polymorphism** — `node.draw()`, `node.getBaseColor()`, `node.getSymbol()` behave differently per subtype without any `instanceof` checks in the rendering loop
- **Encapsulation** — each class manages its own state with private fields and public getters/setters
- **Abstraction** — `Node` defines the contract (type, colour, symbol, draw) without knowing which subclass implements it
- **Enum** — `ToolMode` and `Consumer.ConsumerType` group related constants with associated data
