const GH_USER = "deepakmalviya78533-star";
const GH_REPO = location.hostname.endsWith(".github.io") && location.pathname.split("/")[1]
  ? location.pathname.split("/")[1]
  : "Trubble";
const REPO_URL = `https://github.com/${GH_USER}/${GH_REPO}`;
const RELEASES_URL = `${REPO_URL}/releases/latest`;

// Floating subtle indigo ember particles
const pBox = document.getElementById("particles");
if (pBox) {
  for (let i = 0; i < 24; i++) {
    const d = document.createElement("span");
    d.className = "dot";
    const size = 2 + Math.random() * 3.5;
    d.style.cssText = `
      width:${size}px;height:${size}px;
      left:${Math.random() * 100}%;
      animation-duration:${8 + Math.random() * 12}s;
      animation-delay:${-Math.random() * 14}s;
    `;
    pBox.appendChild(d);
  }
}

// Set GitHub & Releases links across pages
document.querySelectorAll(".gh-link").forEach(a => a.href = REPO_URL);
document.querySelectorAll(".rel-link").forEach(a => a.href = `${REPO_URL}/releases`);

function showToast(msg) {
  let t = document.getElementById("toast");
  if (!t) {
    t = document.createElement("div");
    t.id = "toast";
    t.className = "toast";
    document.body.appendChild(t);
  }
  t.textContent = msg;
  t.style.display = "block";
  setTimeout(() => { t.style.display = "none"; }, 3000);
}

// Auto-detect latest uploaded APK from GitHub Releases (or repo fallback)
let latestApk = null;

const apkPromise = (async () => {
  try {
    const r = await fetch(`https://api.github.com/repos/${GH_USER}/${GH_REPO}/releases?per_page=10`);
    if (r.ok) {
      for (const rel of await r.json()) {
        const asset = (rel.assets || [])
          .filter(a => a.name.toLowerCase().endsWith(".apk"))
          .sort((a, b) => new Date(b.updated_at) - new Date(a.updated_at))[0];
        if (asset) {
          latestApk = {
            url: asset.browser_download_url,
            name: asset.name,
            ver: rel.tag_name || "v1.0.0",
            mb: (asset.size / 1048576).toFixed(1)
          };
          break;
        }
      }
    }
    if (!latestApk) {
      const tr = await fetch(`https://api.github.com/repos/${GH_USER}/${GH_REPO}/git/trees/HEAD?recursive=1`);
      if (tr.ok) {
        const file = ((await tr.json()).tree || [])
          .filter(x => x.type === "blob" && x.path.toLowerCase().endsWith(".apk"))
          .pop();
        if (file) {
          latestApk = {
            url: `${REPO_URL}/raw/HEAD/${encodeURI(file.path)}`,
            name: file.path.split("/").pop(),
            ver: "v1.0.0",
            mb: file.size ? (file.size / 1048576).toFixed(1) : ""
          };
        }
      }
    }
  } catch (e) {}

  document.querySelectorAll(".dl-apk").forEach(btn => {
    btn.href = latestApk ? latestApk.url : RELEASES_URL;
    if (latestApk) btn.setAttribute("download", latestApk.name);
  });

  if (latestApk) {
    document.querySelectorAll(".ver-txt").forEach(el => {
      el.textContent = latestApk.ver;
    });
    document.querySelectorAll(".size-txt").forEach(el => {
      el.textContent = latestApk.mb ? ` · ${latestApk.mb} MB` : "";
    });
  }
  return latestApk;
})();

document.querySelectorAll(".dl-apk").forEach(btn => {
  btn.addEventListener("click", async e => {
    if (!latestApk) {
      e.preventDefault();
      showToast("Fetching latest APK from GitHub...");
      const res = await apkPromise;
      showToast(res ? `Downloading ${res.name}...` : "Opening GitHub Releases...");
      window.location.href = res ? res.url : RELEASES_URL;
    } else {
      showToast(`Downloading ${latestApk.name}...`);
    }
  });
});
