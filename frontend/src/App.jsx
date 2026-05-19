import { useEffect, useState } from "react";
import axios from "axios";
import { PieChart, Pie, Cell, Tooltip, ResponsiveContainer } from "recharts";

function App() {
  const [data, setData] = useState(null);

  useEffect(() => {
    axios
      .get("http://localhost:8000/api/data")
      .then((res) => setData(res.data))
      .catch((err) => console.error(err));
  }, []);

  if (!data) {
    return (
      <div style={{
        display: "flex",
        height: "100vh",
        alignItems: "center",
        justifyContent: "center",
        fontSize: "22px",
        fontWeight: "bold"
      }}>
        🚀 Loading AI DevOps Monitor...
      </div>
    );
  }

  // -----------------------------
  // CHART DATA
  // -----------------------------
  const running = data.pods.filter(p => p.status === "Running").length;
  const notRunning = data.pods.length - running;

  const chartData = [
    { name: "Running", value: running },
    { name: "Not Running", value: notRunning }
  ];

  const COLORS = ["#16a34a", "#ef4444"];

  return (
    <div style={{
      fontFamily: "Arial",
      background: "#f4f7fb",
      minHeight: "100vh",
      padding: "25px"
    }}>

      {/* HEADER */}
      <h1>🚀 AI DevOps Monitor</h1>
      <p style={{ color: "#555" }}>
        Real-time Kubernetes microservices monitoring dashboard
      </p>

      {/* SUMMARY CARDS */}
      <div style={{
        display: "flex",
        gap: "15px",
        marginBottom: "20px"
      }}>
        <Card title="Pods" value={data.pods.length} color="#2563eb" />
        <Card title="Services" value={data.services.length} color="#16a34a" />
        <Card title="Insights" value={data.insights.length} color="#f59e0b" />
      </div>

      {/* CHART SECTION */}
      <Section title="📊 Cluster Health Overview">
        <div style={{ width: "100%", height: 300 }}>
          <ResponsiveContainer>
            <PieChart>
              <Pie
                data={chartData}
                dataKey="value"
                cx="50%"
                cy="50%"
                outerRadius={100}
                label
              >
                {chartData.map((entry, index) => (
                  <Cell key={index} fill={COLORS[index]} />
                ))}
              </Pie>
              <Tooltip />
            </PieChart>
          </ResponsiveContainer>
        </div>

        <div style={{ marginTop: "10px" }}>
          <b>Running Pods:</b> {running} <br />
          <b>Not Running:</b> {notRunning}
        </div>
      </Section>

      {/* PODS */}
      <Section title="📦 Pods">
        {data.pods.map((pod, i) => (
          <div key={i} style={{
            padding: "12px",
            borderRadius: "10px",
            marginBottom: "10px",
            background: pod.status === "Running" ? "#dcfce7" : "#fee2e2",
            border: "1px solid #ddd"
          }}>
            <b>{pod.name}</b><br />
            Status: {pod.status}<br />
            Restarts: {pod.restarts}
          </div>
        ))}
      </Section>

      {/* SERVICES */}
      <Section title="🌐 Services">
        {data.services.map((svc, i) => (
          <div key={i} style={{
            padding: "12px",
            borderRadius: "10px",
            marginBottom: "10px",
            background: "#e0f2fe"
          }}>
            <b>{svc.name}</b><br />
            Type: {svc.type}
          </div>
        ))}
      </Section>

      {/* INSIGHTS */}
      <Section title="🧠 AI Insights">
        {data.insights.map((ins, i) => (
          <div key={i} style={{
            padding: "10px",
            marginBottom: "8px",
            background: "white",
            borderLeft: "5px solid #6366f1",
            borderRadius: "6px"
          }}>
            {ins}
          </div>
        ))}
      </Section>

    </div>
  );
}

/* -----------------------------
   CARD COMPONENT
----------------------------- */
function Card({ title, value, color }) {
  return (
    <div style={{
      flex: 1,
      padding: "15px",
      borderRadius: "12px",
      background: "white",
      boxShadow: "0 2px 10px rgba(0,0,0,0.08)",
      borderTop: `4px solid ${color}`
    }}>
      <h3>{title}</h3>
      <p style={{ fontSize: "24px", fontWeight: "bold" }}>
        {value}
      </p>
    </div>
  );
}

/* -----------------------------
   SECTION WRAPPER
----------------------------- */
function Section({ title, children }) {
  return (
    <div style={{
      background: "white",
      padding: "20px",
      borderRadius: "12px",
      marginBottom: "20px",
      boxShadow: "0 2px 10px rgba(0,0,0,0.06)"
    }}>
      <h2 style={{ marginBottom: "15px" }}>{title}</h2>
      {children}
    </div>
  );
}

export default App;