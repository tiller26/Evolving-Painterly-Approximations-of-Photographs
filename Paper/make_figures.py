import pandas as pd, numpy as np, matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
df = pd.read_csv("fitness_log_init_comparison.csv")
df["run"] = df["mode"].str.split("-").str[0]
df["stage"] = df["mode"].str.extract(r"stage(\d+)").astype(int)
plt.rcParams.update({"font.size": 8, "font.family": "serif"})
col = {"biased": "#1f5fa8", "random": "#c0392b"}
fig, ax = plt.subplots(1, 2, figsize=(6.4, 1.85))
for r in ["biased", "random"]:
    d = df[df.run == r].sort_values("generation")
    e = d[d.generation <= 400]
    ax[0].plot(e.generation, e.fitness, color=col[r], lw=.9, label={"biased":"informed","random":"random"}[r])
    d2 = d[d.generation > 40]
    ax[1].plot(d2.generation, d2.fitness, color=col[r], lw=.3, alpha=.25)
    end = d2.groupby("stage").generation.max().values
    se = d2[d2.generation.isin(end)]
    ax[1].plot(se.generation, se.fitness, color=col[r], lw=1.0, label={"biased":"informed","random":"random"}[r]+" (stage end)")
for s in (20, 40): ax[0].axvline(s, color="grey", ls=":", lw=.7)
ax[0].set_xlabel("generation"); ax[0].set_ylabel("best fitness (lower = better)")
ax[0].set_title("(a) first 400 generations")
ax[1].set_xscale("log"); ax[1].set_xlabel("generation (log scale)")
ax[1].set_title("(b) generations 41-29,865")
ax[0].legend(frameon=False); ax[1].legend(frameon=False, fontsize=6.5)
plt.tight_layout(); plt.savefig("Paper/figures/convergence.pdf"); plt.close()

# stats on stage-end fitness (all four pyramid levels, stage>=2 -> gen>40)
rows = []
for lo, hi in [(41, 1000), (1001, 10000), (10001, 29865)]:
    row = [f"{lo}--{hi}"]
    for r in ["biased", "random"]:
        d = df[(df.run == r) & (df.generation >= lo) & (df.generation <= hi)]
        se = d[d.generation % 20 == 0].fitness
        row += [se.mean(), se.std(), se.min()]
    rows.append(row)
for r in rows: print(r)
# stagnation share
for r in ["biased", "random"]:
    d = df[df.run == r].set_index("generation").fitness
    t = s = 0
    for g in d.index:
        if g > 60 and g % 20 != 1 and g - 1 in d.index:
            t += 1; s += ((d[g-1]-d[g])/d[g-1] < 0.002)
    print(r, "stagnating share", s/t, "n", t)
    print(r, "within-stage increases", sum(1 for g in d.index if g%20!=1 and g-1 in d.index and d[g]>d[g-1]+1e-12))
print("gens", df.generation.max(), "stages", df.stage.max()+1)
# generation at which stage-end fitness first <= 0.07 / 0.10
for r in ["biased","random"]:
    d = df[(df.run==r)&(df.generation%20==0)&(df.generation>40)]
    for th in (0.10,0.08,0.07):
        h = d[d.fitness<=th]
        print(r, th, h.generation.min() if len(h) else None)
