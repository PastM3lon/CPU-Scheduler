import os
import pandas as pd
import matplotlib.pyplot as plt

df = pd.read_csv("experiment_results.csv")
os.makedirs("graphs", exist_ok=True)

for tc in df["TestCase"].unique():
    sub = df[df["TestCase"] == tc]
    acs = sub[sub["Algorithm"] == "ACS"]
    sjf = sub[sub["Algorithm"] == "SJF"]

    fig, axes = plt.subplots(1, 2, figsize=(13, 5))
    for q_val, grp in acs.groupby("Q"):
        grp = grp.sort_values("CS")
        axes[0].plot(grp["CS"], grp["AvgWaiting"], marker="o", label=f"ACS (Q={q_val})")
        axes[1].plot(grp["CS"], grp["AvgTurnaround"], marker="o", label=f"ACS (Q={q_val})")

    sjf_sorted = sjf.sort_values("CS")
    axes[0].plot(sjf_sorted["CS"], sjf_sorted["AvgWaiting"], marker="s", linestyle="--", color="black", label="SJF")
    axes[1].plot(sjf_sorted["CS"], sjf_sorted["AvgTurnaround"], marker="s", linestyle="--", color="black", label="SJF")

    axes[0].set_title(f"{tc}: Avg Waiting vs CS")
    axes[0].set_xlabel("CS")
    axes[0].set_ylabel("Avg Waiting Time")
    axes[0].grid(True, linestyle=":", alpha=0.6)
    axes[0].legend()

    axes[1].set_title(f"{tc}: Avg Turnaround vs CS")
    axes[1].set_xlabel("CS")
    axes[1].set_ylabel("Avg Turnaround Time")
    axes[1].grid(True, linestyle=":", alpha=0.6)
    axes[1].legend()

    plt.tight_layout()
    plt.savefig(f"graphs/{tc}_cs.png", dpi=200)
    plt.close()

    fig, axes = plt.subplots(1, 2, figsize=(13, 5))
    for cs_val, grp in acs.groupby("CS"):
        grp = grp.sort_values("Q")
        axes[0].plot(grp["Q"], grp["AvgWaiting"], marker="o", label=f"ACS (CS={cs_val})")
        axes[1].plot(grp["Q"], grp["AvgTurnaround"], marker="o", label=f"ACS (CS={cs_val})")

    axes[0].set_title(f"{tc}: Avg Waiting vs Q")
    axes[0].set_xlabel("Q")
    axes[0].set_ylabel("Avg Waiting Time")
    axes[0].grid(True, linestyle=":", alpha=0.6)
    axes[0].legend()

    axes[1].set_title(f"{tc}: Avg Turnaround vs Q")
    axes[1].set_xlabel("Q")
    axes[1].set_ylabel("Avg Turnaround Time")
    axes[1].grid(True, linestyle=":", alpha=0.6)
    axes[1].legend()

    plt.tight_layout()
    plt.savefig(f"graphs/{tc}_q.png", dpi=200)
    plt.close()

print("Done. Graphs saved in CPU_Scheduler/graphs/")
