from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from kubernetes import client, config

# -----------------------------------
# Load Kubernetes Config
# -----------------------------------
try:
    config.load_kube_config()
    print("Kubernetes config loaded")
except Exception as e:
    print("Kubernetes config failed:", e)

# -----------------------------------
# FastAPI App
# -----------------------------------
app = FastAPI()

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

TARGET_NAMESPACE = "default"

# -----------------------------------
# CLEAN POD NAME FUNCTION
# -----------------------------------
def clean_pod_name(pod):
    """
    Best practice:
    1. Try label 'app'
    2. Else split name
    3. Else fallback full name
    """

    # 1. Try Kubernetes label (BEST)
    if pod.metadata.labels and "app" in pod.metadata.labels:
        return pod.metadata.labels["app"]

    # 2. Fallback: split ReplicaSet name
    if pod.metadata.name:
        return pod.metadata.name.split("-")[0]

    # 3. Final fallback
    return "unknown-service"


# -----------------------------------
# GET PODS (CLEAN NAMES)
# -----------------------------------
def get_pods():
    try:
        v1 = client.CoreV1Api()
        pods = v1.list_pod_for_all_namespaces(watch=False)

        pod_list = []

        for pod in pods.items:

            if pod.metadata.namespace != TARGET_NAMESPACE:
                continue

            pod_list.append({
                "name": clean_pod_name(pod),   # ✅ CLEAN NAME HERE
                "full_name": pod.metadata.name,  # optional debug
                "namespace": pod.metadata.namespace,
                "status": pod.status.phase,
                "restarts": sum(
                    cs.restart_count
                    for cs in (pod.status.container_statuses or [])
                ),
            })

        return pod_list

    except Exception as e:
        return [{"error": str(e)}]


# -----------------------------------
# GET SERVICES
# -----------------------------------
def get_services():
    try:
        v1 = client.CoreV1Api()
        services = v1.list_service_for_all_namespaces(watch=False)

        service_list = []

        for svc in services.items:

            if svc.metadata.namespace != TARGET_NAMESPACE:
                continue

            service_list.append({
                "name": svc.metadata.name,
                "namespace": svc.metadata.namespace,
                "type": svc.spec.type,
            })

        return service_list

    except Exception as e:
        return [{"error": str(e)}]


# -----------------------------------
# AI INSIGHTS
# -----------------------------------
def generate_insights(pods):

    healthy = 0
    unhealthy = 0
    restarting = 0
    insights = []

    for pod in pods:

        if "error" in pod:
            continue

        name = pod.get("name", "")
        status = pod.get("status", "")
        restarts = pod.get("restarts", 0)

        if status == "Running":
            healthy += 1
        else:
            unhealthy += 1
            insights.append(f"⚠️ {name} is not running ({status})")

        if restarts > 0:
            restarting += 1
            insights.append(f"🔁 {name} restarted {restarts} times")

    insights.append(f"✅ {healthy} pods are healthy")

    if unhealthy == 0:
        insights.append("🚀 No unhealthy pods detected")
    else:
        insights.append(f"❌ {unhealthy} unhealthy pods detected")

    if restarting > 0:
        insights.append(f"⚠️ {restarting} pods had restarts")

    insights.append("🔗 Microservices running successfully")
    insights.append("📡 Cluster monitoring active")

    total = healthy + unhealthy
    score = int((healthy / total) * 100) if total > 0 else 0

    insights.append(f"🔥 Cluster Health Score: {score}%")

    return insights


# -----------------------------------
# DEPENDENCY MAP
# -----------------------------------
def generate_dependency_map(pods, services):

    dependency_map = []

    for svc in services:

        if "error" in svc:
            continue

        svc_name = svc.get("name", "").lower()
        matched_pods = []

        for pod in pods:

            if "error" in pod:
                continue

            pod_name = pod.get("name", "").lower()

            if svc_name in pod_name or pod_name in svc_name:
                matched_pods.append(pod.get("name"))

        dependency_map.append({
            "service": svc.get("name"),
            "possible_pods": matched_pods
        })

    return dependency_map


# -----------------------------------
# PROMETHEUS LINKS
# -----------------------------------
def prometheus_links():
    return {
        "order_service_metrics": "http://localhost:9091/actuator/prometheus",
        "inventory_service_metrics": "http://localhost:8082/actuator/prometheus",
        "notification_service_metrics": "http://localhost:8083/actuator/prometheus",
    }


# -----------------------------------
# MAIN API
# -----------------------------------
@app.get("/api/data")
def get_data():

    pods = get_pods()
    services = get_services()

    return {
        "pods": pods,
        "services": services,
        "insights": generate_insights(pods),
        "dependency_map": generate_dependency_map(pods, services),
        "metrics": prometheus_links()
    }


# -----------------------------------
# HEALTH
# -----------------------------------
@app.get("/api/health")
def health():
    return {
        "status": "UP",
        "service": "AI-DevOps-Monitor"
    }


# -----------------------------------
# ROOT
# -----------------------------------
@app.get("/")
def home():
    return {
        "message": "AI DevOps Monitor Running"
    }