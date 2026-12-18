import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signOut,
  onAuthStateChanged,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  updateDoc,
  onSnapshot,
  serverTimestamp,
  orderBy,
  query,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";

// Synchronized directly with app/google-services.json and res/values/strings.xml
const firebaseConfig = {
  apiKey: "AIzaSyA-To7JbXO9TiL79E78nCBnhZGAjXZ55r4",
  authDomain: "gen-lang-client-0413516718.firebaseapp.com",
  projectId: "gen-lang-client-0413516718",
  storageBucket: "gen-lang-client-0413516718.firebasestorage.app",
  messagingSenderId: "134994586577",
};

const FIRESTORE_DATABASE_ID = "ai-studio-android-be010625-7225-40cd-afa0-dd1058dc534a";

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app, FIRESTORE_DATABASE_ID);

const STATUS_LABELS = {
  PENDING: "در انتظار بررسی",
  IN_PROGRESS: "در حال انجام",
  NEEDS_INFO: "نیاز به مدرک / توضیح",
  COMPLETED: "تکمیل شده",
  REJECTED: "رد شده",
};

const googleSignInBtn = document.getElementById("googleSignInBtn");
const signOutBtn = document.getElementById("signOutBtn");
const userChip = document.getElementById("userChip");
const userEmail = document.getElementById("userEmail");
const authPromptCard = document.getElementById("authPromptCard");
const dashboardSection = document.getElementById("dashboardSection");
const ordersList = document.getElementById("ordersList");
const searchInput = document.getElementById("searchInput");
const statusFilter = document.getElementById("statusFilter");

let unsubscribeOrders = null;
let currentOrders = [];
let currentUid = null;

googleSignInBtn.addEventListener("click", async () => {
  try {
    await signInWithPopup(auth, new GoogleAuthProvider());
  } catch (err) {
    alert("خطا در ورود گوگل: " + err.message);
  }
});

signOutBtn.addEventListener("click", async () => {
  await signOut(auth);
});

searchInput.addEventListener("input", renderOrders);
statusFilter.addEventListener("change", renderOrders);

onAuthStateChanged(auth, (user) => {
  if (unsubscribeOrders) {
    unsubscribeOrders();
    unsubscribeOrders = null;
  }
  if (!user) {
    currentUid = null;
    currentOrders = [];
    googleSignInBtn.classList.remove("hidden");
    userChip.classList.add("hidden");
    authPromptCard.classList.remove("hidden");
    dashboardSection.classList.add("hidden");
    return;
  }

  currentUid = user.uid;
  userEmail.textContent = user.email || user.displayName || user.uid;
  googleSignInBtn.classList.add("hidden");
  userChip.classList.remove("hidden");
  authPromptCard.classList.add("hidden");
  dashboardSection.classList.remove("hidden");

  const ordersRef = query(
    collection(db, "users", user.uid, "kafinetOrders"),
    orderBy("clientTimeMs", "desc")
  );
  unsubscribeOrders = onSnapshot(ordersRef, (snapshot) => {
    currentOrders = snapshot.docs.map((d) => ({ id: d.id, ...d.data() }));
    updateStats();
    renderOrders();
  });
});

function updateStats() {
  const total = currentOrders.length;
  const active = currentOrders.filter((o) =>
    ["PENDING", "IN_PROGRESS", "NEEDS_INFO"].includes(o.status)
  ).length;
  const done = currentOrders.filter((o) => o.status === "COMPLETED").length;
  const rev = currentOrders.reduce((acc, o) => acc + (Number(o.feeToman) || 0), 0);

  document.getElementById("statTotal").textContent = total.toLocaleString("en-US");
  document.getElementById("statActive").textContent = active.toLocaleString("en-US");
  document.getElementById("statDone").textContent = done.toLocaleString("en-US");
  document.getElementById("statRevenue").textContent = rev.toLocaleString("en-US");
}

function renderOrders() {
  const q = (searchInput.value || "").trim().toLowerCase();
  const filterStatus = statusFilter.value;

  const filtered = currentOrders.filter((o) => {
    const statusOk = filterStatus === "ALL" || o.status === filterStatus;
    const textMatch =
      !q ||
      (o.serviceTitle || "").toLowerCase().includes(q) ||
      (o.applicantName || "").toLowerCase().includes(q) ||
      (o.phone || "").toLowerCase().includes(q) ||
      (o.nationalCodeOrRef || "").toLowerCase().includes(q);
    return statusOk && textMatch;
  });

  if (filtered.length === 0) {
    ordersList.innerHTML = `<div class="card"><p class="meta">سفارشی مطابق فیلتر فعلی یافت نشد.</p></div>`;
    return;
  }

  ordersList.innerHTML = "";
  filtered.forEach((order) => {
    const card = document.createElement("article");
    card.className = "order-card";

    const stLabel = STATUS_LABELS[order.status] || order.status;
    card.innerHTML = `
      <div class="order-head">
        <span class="status-pill status-${order.status}">${stLabel}</span>
        <span class="meta">${order.jalaliDateStr || ""}</span>
      </div>
      <strong>${escapeHtml(order.serviceTitle || "")}</strong>
      <div class="meta">متقاضی: ${escapeHtml(order.applicantName || "—")} • تماس: ${escapeHtml(order.phone || "—")}</div>
      <div class="meta">کد ملی / پیگیری: ${escapeHtml(order.nationalCodeOrRef || "—")} • تعرفه: ${(Number(order.feeToman) || 0).toLocaleString("en-US")} تومان</div>
      ${order.attachmentName ? `<div class="meta">فایل پیوست: ${escapeHtml(order.attachmentName)}</div>` : ""}
      ${order.description ? `<p>${escapeHtml(order.description)}</p>` : ""}
      <div class="order-controls">
        <select class="status-select">
          ${Object.entries(STATUS_LABELS)
            .map(([k, v]) => `<option value="${k}" ${order.status === k ? "selected" : ""}>${v}</option>`)
            .join("")}
        </select>
        <textarea rows="2" class="reply-input" placeholder="پاسخ یا کد رهگیری برای نمایش در اپلیکیشن کاربر...">${escapeHtml(order.adminReply || "")}</textarea>
        <button class="btn primary save-btn">ذخیره وضعیت و ارسال پاسخ</button>
      </div>
    `;

    const selectEl = card.querySelector(".status-select");
    const replyEl = card.querySelector(".reply-input");
    const saveBtn = card.querySelector(".save-btn");

    saveBtn.addEventListener("click", async () => {
      if (!currentUid) return;
      saveBtn.disabled = true;
      saveBtn.textContent = "در حال ذخیره...";
      try {
        await updateDoc(doc(db, "users", currentUid, "kafinetOrders", order.id), {
          status: selectEl.value,
          adminReply: (replyEl.value || "").trim().slice(0, 1000),
          updatedAt: serverTimestamp(),
        });
        saveBtn.textContent = "ذخیره و همگام شد ✓";
      } catch (err) {
        alert("خطا در بروزرسانی سفارش: " + err.message);
        saveBtn.textContent = "ذخیره وضعیت و ارسال پاسخ";
      } finally {
        setTimeout(() => {
          saveBtn.disabled = false;
          saveBtn.textContent = "ذخیره وضعیت و ارسال پاسخ";
        }, 1200);
      }
    });

    ordersList.appendChild(card);
  });
}

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}
