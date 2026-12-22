import { initializeApp } from "https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js";
import {
  getAuth,
  getRedirectResult,
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
  signInWithRedirect,
  signOut
} from "https://www.gstatic.com/firebasejs/11.0.2/firebase-auth.js";
import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getFirestore,
  onSnapshot,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch
} from "https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js";

// ============================================================
// Firebase Configuration (Matches Android google-services.json
// and firebase.json database ID)
// ============================================================
const firebaseConfig = {
  apiKey: "AIzaSyA79mxF6CAPVYQ9HPbM5PvCfy0Q1mWAvR0",
  authDomain: "gen-lang-client-0486329518.firebaseapp.com",
  projectId: "gen-lang-client-0486329518",
  storageBucket: "gen-lang-client-0486329518.firebasestorage.app",
  messagingSenderId: "904467558151"
};

const FIRESTORE_DB_ID = "ai-studio-android-wuducafe-68493a06-2998-4c48-9e81-3d4f57d70879";
const BOOTSTRAPPED_ADMIN_EMAIL = "wudinehlakew@gmail.com";

const fbApp = initializeApp(firebaseConfig);
const auth = getAuth(fbApp);
const db = getFirestore(fbApp, FIRESTORE_DB_ID);
const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: "select_account" });

// ============================================================
// Static Catalog Fallback (Guest Preview + Starter Menu Seed)
// ============================================================
const STARTER_CATEGORIES = [
  { id: "cat_coffee", name: "Jebena & Coffee", description: "Single-origin Ethiopian Arabica brewed fresh", displayOrder: 1, active: true },
  { id: "cat_breakfast", name: "Breakfast", description: "Warm Ethiopian morning favorites & honey plates", displayOrder: 2, active: true },
  { id: "cat_grill", name: "Sandwiches & Grill", description: "House-spiced clubs, wraps & crispy sides", displayOrder: 3, active: true },
  { id: "cat_juice", name: "Juices & Pastries", description: "Fresh pressed mango, avocado & flaky bakes", displayOrder: 4, active: true }
];

const STARTER_PRODUCTS = [
  {
    id: "prod_jebena_buna",
    categoryId: "cat_coffee",
    categoryName: "Jebena & Coffee",
    name: "Yirgacheffe Jebena Buna",
    description: "Traditional clay-pot roasted Ethiopian coffee served aromatic with rue herb.",
    priceEtb: 95,
    prepTimeMinutes: 8,
    imageKey: "hero",
    active: true,
    featured: true,
    ratingAvg: 4.9,
    ratingCount: 42
  },
  {
    id: "prod_iced_macchiato",
    categoryId: "cat_coffee",
    categoryName: "Jebena & Coffee",
    name: "Wudu Caramel Macchiato",
    description: "Double-shot Ethiopian espresso layered over chilled milk and spiced honey caramel.",
    priceEtb: 185,
    prepTimeMinutes: 6,
    imageKey: "coffee",
    active: true,
    featured: true,
    ratingAvg: 4.8,
    ratingCount: 31
  },
  {
    id: "prod_special_chechebsa",
    categoryId: "cat_breakfast",
    categoryName: "Breakfast",
    name: "Special Honey Chechebsa",
    description: "Crisp spiced flatbread tossed in niter kibbeh, Tigray honey, scrambled eggs & avocado.",
    priceEtb: 340,
    prepTimeMinutes: 15,
    imageKey: "breakfast",
    active: true,
    featured: true,
    ratingAvg: 4.9,
    ratingCount: 58
  },
  {
    id: "prod_ful_medames",
    categoryId: "cat_breakfast",
    categoryName: "Breakfast",
    name: "Wudu Special Ful",
    description: "Slow-simmered fava beans topped with fresh tomato, chili, feta & warm bread.",
    priceEtb: 280,
    prepTimeMinutes: 12,
    imageKey: "breakfast",
    active: true,
    featured: false,
    ratingAvg: 4.7,
    ratingCount: 24
  },
  {
    id: "prod_chicken_club",
    categoryId: "cat_grill",
    categoryName: "Sandwiches & Grill",
    name: "Berbere Chicken Club",
    description: "Triple-decker grilled chicken breast, fried egg, crisp greens & seasoned fries.",
    priceEtb: 460,
    prepTimeMinutes: 18,
    imageKey: "sandwich",
    active: true,
    featured: true,
    ratingAvg: 4.8,
    ratingCount: 39
  },
  {
    id: "prod_mango_smoothie",
    categoryId: "cat_juice",
    categoryName: "Juices & Pastries",
    name: "Arba Minch Mango Blend",
    description: "Thick cold-pressed Ethiopian mango smoothie finished with fresh lime & mint.",
    priceEtb: 195,
    prepTimeMinutes: 5,
    imageKey: "sandwich",
    active: true,
    featured: false,
    ratingAvg: 4.9,
    ratingCount: 27
  },
  {
    id: "prod_butter_croissant",
    categoryId: "cat_juice",
    categoryName: "Juices & Pastries",
    name: "Almond Butter Croissant",
    description: "Flaky golden French-style pastry baked every morning to pair with buna.",
    priceEtb: 160,
    prepTimeMinutes: 5,
    imageKey: "coffee",
    active: true,
    featured: false,
    ratingAvg: 4.7,
    ratingCount: 19
  }
];

const STARTER_PROMOTIONS = [
  {
    id: "promo_wudu10",
    code: "WUDU10",
    title: "Welcome 10% Off",
    description: "Save 10% on orders 250 ETB and above",
    discountPercent: 10,
    minOrderEtb: 250,
    active: true
  }
];

const PAYMENT_METHODS = {
  TELEBIRR: {
    key: "TELEBIRR",
    name: "Telebirr",
    accountTitle: "Personal Telebirr",
    accountNumber: "0951942426",
    instructions: "Open Telebirr App → Send Money → Enter 0951942426 (Personal Account) and paste your Transaction ID below."
  },
  CBE: {
    key: "CBE",
    name: "CBE Transfer",
    accountTitle: "Personal CBE Account",
    accountNumber: "1000695827699",
    instructions: "Transfer via Commercial Bank of Ethiopia mobile banking to Account 1000695827699 and enter FT Reference."
  },
  CBE_BIRR: {
    key: "CBE_BIRR",
    name: "CBE Birr",
    accountTitle: "Personal CBE Birr",
    accountNumber: "0951942426",
    instructions: "Dial *847# or open CBE Birr → Send Money to 0951942426 (Personal Account), then enter confirmation reference."
  }
};

const ORDER_STEPS = [
  { key: "PENDING", label: "Pending" },
  { key: "CONFIRMED", label: "Confirmed" },
  { key: "PREPARING", label: "Preparing" },
  { key: "READY_FOR_PICKUP", label: "Ready" },
  { key: "OUT_FOR_DELIVERY", label: "On Way" },
  { key: "DELIVERED", label: "Delivered" }
];

// ============================================================
// Application State
// ============================================================
const LOCAL_ACCOUNTS_KEY = "wudu_web_phone_accounts_v1";
const LOCAL_ACTIVE_KEY = "wudu_web_active_local_v1";
const LOCAL_CART_KEY = "wudu_web_cart_v1";
const LOCAL_WISHLIST_KEY = "wudu_web_wishlist_v1";

const state = {
  firebaseUser: null,
  localAccount: loadActiveLocalAccount(),
  userProfile: null,
  isAdmin: false,
  isRider: false,
  riderProfile: null,

  activePortal: "CUSTOMER", // CUSTOMER | ADMIN | RIDER
  customerView: "menu",     // menu | orders | favorites | account
  adminTab: "overview",     // overview | orders | payments | menu | people

  searchQuery: "",
  selectedCategoryId: null,

  categories: [...STARTER_CATEGORIES],
  products: [...STARTER_PRODUCTS],
  promotions: [...STARTER_PROMOTIONS],

  cart: loadSavedCart(),
  appliedPromo: null,
  wishlistIds: new Set(loadSavedWishlist()),

  addresses: [],
  orders: [],
  reviews: [],
  notifications: [],
  seenNotifIds: new Set(),
  notifInitialized: false,

  // Admin streams
  allOrders: [],
  allPayments: [],
  allUsers: [],
  allRiders: [],
  adminNotifications: [],

  // Rider streams
  riderAvailableOrders: [],
  riderAssignedOrders: [],

  // Unsubscribe handles
  unsubs: [],
  adminUnsubs: [],
  riderUnsubs: []
};

// ============================================================
// Utilities
// ============================================================
function esc(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

function fmtEtb(num) {
  return `${Math.round(Number(num || 0)).toLocaleString()} ETB`;
}

function fmtDate(ts) {
  if (!ts) return "Just now";
  try {
    const d = typeof ts.toDate === "function" ? ts.toDate() : new Date(ts);
    return d.toLocaleString(undefined, { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" });
  } catch {
    return "Just now";
  }
}

function toast(msg) {
  const wrap = document.getElementById("toastContainer");
  const el = document.createElement("div");
  el.className = "toast";
  el.textContent = msg;
  wrap.appendChild(el);
  setTimeout(() => el.remove(), 3800);
}

function normalizeNineDigits(raw) {
  const digits = String(raw || "").replace(/\D/g, "");
  if (digits.startsWith("251") && digits.length >= 12) return digits.slice(3, 12);
  if (digits.startsWith("0") && digits.length >= 10) return digits.slice(1, 10);
  return digits.slice(0, 9);
}

async function sha256Hex(text) {
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return Array.from(new Uint8Array(buf)).map((b) => b.toString(16).padStart(2, "0")).join("");
}

function loadSavedCart() {
  try {
    const raw = localStorage.getItem(LOCAL_CART_KEY);
    return raw ? JSON.parse(raw) : [];
  } catch {
    return [];
  }
}

function persistCart() {
  try {
    localStorage.setItem(LOCAL_CART_KEY, JSON.stringify(state.cart));
  } catch { /* ignore */ }
}

function loadSavedWishlist() {
  try {
    const raw = localStorage.getItem(LOCAL_WISHLIST_KEY);
    return raw ? JSON.parse(raw) : [];
  } catch {
    return [];
  }
}

function persistWishlist() {
  try {
    localStorage.setItem(LOCAL_WISHLIST_KEY, JSON.stringify(Array.from(state.wishlistIds)));
  } catch { /* ignore */ }
}

function loadPhoneAccounts() {
  try {
    return JSON.parse(localStorage.getItem(LOCAL_ACCOUNTS_KEY) || "[]");
  } catch {
    return [];
  }
}

function savePhoneAccounts(list) {
  localStorage.setItem(LOCAL_ACCOUNTS_KEY, JSON.stringify(list));
}

function loadActiveLocalAccount() {
  try {
    return JSON.parse(localStorage.getItem(LOCAL_ACTIVE_KEY) || "null");
  } catch {
    return null;
  }
}

function setActiveLocalAccount(rec) {
  state.localAccount = rec;
  if (rec) localStorage.setItem(LOCAL_ACTIVE_KEY, JSON.stringify(rec));
  else localStorage.removeItem(LOCAL_ACTIVE_KEY);
}

function isAuthenticatedForOrdering() {
  return Boolean(state.firebaseUser || state.localAccount);
}

function isCloudConnected() {
  return Boolean(state.firebaseUser);
}

function clearListeners(arr) {
  while (arr.length) {
    try { arr.pop()(); } catch { /* ignore */ }
  }
}

function artSvgForKey(key) {
  if (key === "breakfast") {
    return `<svg viewBox="0 0 120 90" width="94" height="72" aria-hidden="true">
      <ellipse cx="60" cy="52" rx="42" ry="24" fill="#FFF4E6" stroke="#D97706" stroke-width="3"/>
      <ellipse cx="60" cy="50" rx="31" ry="16" fill="#C85322"/>
      <circle cx="48" cy="48" r="8" fill="#FDE047"/><circle cx="48" cy="48" r="4" fill="#F59E0B"/>
      <path d="M62 42 Q76 38 78 52 Q66 58 60 50 Z" fill="#65A30D"/>
    </svg>`;
  }
  if (key === "sandwich") {
    return `<svg viewBox="0 0 120 90" width="94" height="72" aria-hidden="true">
      <path d="M22 52 L60 22 L98 52 Z" fill="#F6C478" stroke="#854D0E" stroke-width="2.5"/>
      <rect x="24" y="52" width="72" height="8" rx="3" fill="#4D7C0F"/>
      <rect x="22" y="60" width="76" height="10" rx="4" fill="#B84A27"/>
    </svg>`;
  }
  return `<svg viewBox="0 0 120 90" width="90" height="72" aria-hidden="true">
    <ellipse cx="60" cy="68" rx="30" ry="7" fill="#1B0F0A" opacity="0.4"/>
    <path d="M36 34 H84 L78 64 C76 70, 44 70, 42 64 Z" fill="#FFF8EE" stroke="#D97706" stroke-width="2.5"/>
    <ellipse cx="60" cy="34" rx="24" ry="5" fill="#4A2B1D"/>
    <path d="M82 40 C94 40, 94 56, 80 56" fill="none" stroke="#FFF8EE" stroke-width="4" stroke-linecap="round"/>
  </svg>`;
}

const REPO_DRAWABLE_BASE = "https://raw.githubusercontent.com/Wudineh1447/Wudu-Cafe-Online-Food-Delivery/main/app/src/main/res/drawable";

const DRAWABLE_BY_KEY = {
  hero: `${REPO_DRAWABLE_BASE}/img_hero_cafe_1796496072214.jpg`,
  breakfast: `${REPO_DRAWABLE_BASE}/img_food_breakfast_1796496072489.jpg`,
  coffee: `${REPO_DRAWABLE_BASE}/img_food_coffee_1796496072739.jpg`,
  sandwich: `${REPO_DRAWABLE_BASE}/img_food_sandwich_1796496073587.jpg`
};

function productImageMarkup(product) {
  if (product.imageBase64 && product.imageBase64.length > 40) {
    const src = product.imageBase64.startsWith("data:")
      ? product.imageBase64
      : `data:image/jpeg;base64,${product.imageBase64}`;
    return `<img src="${esc(src)}" alt="${esc(product.name)}" loading="lazy" />`;
  }
  const photoUrl = DRAWABLE_BY_KEY[product.imageKey] || DRAWABLE_BY_KEY.coffee;
  return `<img src="${esc(photoUrl)}" alt="${esc(product.name)}" loading="lazy" onerror="this.style.display='none'; this.nextElementSibling.style.display='flex';" /><span class="fallback-art" style="display:none;">${artSvgForKey(product.imageKey)}</span>`;
}

// ============================================================
// Firebase Auth & Live Firestore Subscriptions
// ============================================================
onAuthStateChanged(auth, async (user) => {
  clearListeners(state.unsubs);
  clearListeners(state.adminUnsubs);
  clearListeners(state.riderUnsubs);
  state.firebaseUser = user;
  state.isAdmin = false;
  state.isRider = false;
  state.riderProfile = null;

  if (!user) {
    state.userProfile = null;
    state.categories = [...STARTER_CATEGORIES];
    state.products = [...STARTER_PRODUCTS];
    state.promotions = [...STARTER_PROMOTIONS];
    state.orders = loadLocalPreviewOrders();
    state.addresses = loadLocalAddresses();
    state.notifications = [];
    if (state.activePortal !== "CUSTOMER") state.activePortal = "CUSTOMER";
    renderAll();
    return;
  }

  try {
    await ensureCloudUserProfile(user);
    subscribeCustomerCloudData(user);
  } catch (err) {
    console.error("Cloud init error:", err);
    toast("Signed in! Waiting for cloud sync...");
  }
  renderAll();
});

async function ensureCloudUserProfile(user) {
  const uid = user.uid;
  const userRef = doc(db, "users", uid);
  const snap = await getDoc(userRef);
  const isBootAdmin = (user.email || "").toLowerCase() === BOOTSTRAPPED_ADMIN_EMAIL && user.emailVerified;

  if (!snap.exists()) {
    const fallbackName = (user.displayName || user.email?.split("@")[0] || "Wudu Guest").slice(0, 80);
    const localPhone = state.localAccount?.phoneE164 || "";
    const payload = {
      userId: uid,
      displayName: state.localAccount?.fullName || fallbackName,
      email: (user.email || "").slice(0, 120),
      phone: localPhone,
      role: isBootAdmin ? "ADMIN" : "CUSTOMER",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    };
    await setDoc(userRef, payload);
  }
}

function subscribeCustomerCloudData(user) {
  const uid = user.uid;
  const isBootAdmin = (user.email || "").toLowerCase() === BOOTSTRAPPED_ADMIN_EMAIL && user.emailVerified;

  state.unsubs.push(
    onSnapshot(doc(db, "users", uid), (snap) => {
      state.userProfile = snap.exists() ? { id: snap.id, ...snap.data() } : {
        userId: uid,
        displayName: user.displayName || "Wudu Customer",
        email: user.email || "",
        phone: "",
        role: isBootAdmin ? "ADMIN" : "CUSTOMER"
      };
      renderHeaderAndBanner();
      if (state.customerView === "account") renderAccountView();
    })
  );

  // Categories
  state.unsubs.push(
    onSnapshot(collection(db, "categories"), (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .filter((c) => c.active !== false)
        .sort((a, b) => (a.displayOrder || 0) - (b.displayOrder || 0));
      state.categories = list.length ? list : [...STARTER_CATEGORIES];
      renderMenuView();
    }, () => {})
  );

  // Products
  state.unsubs.push(
    onSnapshot(collection(db, "products"), (snap) => {
      const list = snap.docs.map((d) => ({ id: d.id, ...d.data() })).filter((p) => p.active !== false);
      state.products = list.length ? list : [...STARTER_PRODUCTS];
      renderMenuView();
      renderFavoritesView();
    }, () => {})
  );

  // Promotions
  state.unsubs.push(
    onSnapshot(collection(db, "promotions"), (snap) => {
      const list = snap.docs.map((d) => ({ id: d.id, ...d.data() })).filter((p) => p.active !== false);
      state.promotions = list.length ? list : [...STARTER_PROMOTIONS];
      renderMenuView();
    }, () => {})
  );

  // Wishlist
  state.unsubs.push(
    onSnapshot(collection(db, "users", uid, "wishlist"), (snap) => {
      state.wishlistIds = new Set(snap.docs.map((d) => d.data().productId || d.id));
      renderHeaderAndBanner();
      renderMenuView();
      renderFavoritesView();
    }, () => {})
  );

  // Addresses
  state.unsubs.push(
    onSnapshot(collection(db, "users", uid, "addresses"), (snap) => {
      state.addresses = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      if (state.customerView === "account") renderAccountView();
    }, () => {})
  );

  // Customer Orders
  state.unsubs.push(
    onSnapshot(query(collection(db, "orders"), where("customerId", "==", uid)), (snap) => {
      state.orders = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      renderHeaderAndBanner();
      renderOrdersView();
    }, () => {})
  );

  // Notifications
  state.unsubs.push(
    onSnapshot(collection(db, "users", uid, "notifications"), (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      if (!state.notifInitialized) {
        list.forEach((n) => state.seenNotifIds.add(n.id));
        state.notifInitialized = true;
      } else {
        list.forEach((n) => {
          if (!state.seenNotifIds.has(n.id)) {
            state.seenNotifIds.add(n.id);
            if (!n.read) {
              const prefix = n.targetPortal === "RIDER" ? "🚴 " : "🔔 ";
              toast(`${prefix}${n.title}: ${n.message}`);
            }
          }
        });
      }
      state.notifications = list;
      renderHeaderAndBanner();
      if (state.activePortal === "RIDER") renderRiderPortal();
    }, () => {})
  );

  // Admin Check
  state.unsubs.push(
    onSnapshot(doc(db, "admins", uid), (snap) => {
      const nextAdmin = isBootAdmin || snap.exists();
      if (nextAdmin !== state.isAdmin) {
        state.isAdmin = nextAdmin;
        clearListeners(state.adminUnsubs);
        if (state.isAdmin) subscribeAdminStreams();
        else if (state.activePortal === "ADMIN") state.activePortal = "CUSTOMER";
        renderAll();
      }
    }, () => {
      if (isBootAdmin && !state.isAdmin) {
        state.isAdmin = true;
        subscribeAdminStreams();
        renderAll();
      }
    })
  );

  // Rider Check
  state.unsubs.push(
    onSnapshot(doc(db, "delivery_personnel", uid), (snap) => {
      const rider = snap.exists() ? { id: snap.id, ...snap.data() } : null;
      const unlocked = Boolean(rider && rider.approved === true);
      state.riderProfile = rider;
      if (unlocked !== state.isRider) {
        state.isRider = unlocked;
        clearListeners(state.riderUnsubs);
        if (unlocked) subscribeRiderStreams(uid);
        else if (state.activePortal === "RIDER") state.activePortal = "CUSTOMER";
        renderAll();
      } else if (unlocked && state.activePortal === "RIDER") {
        renderRiderPortal();
      }
    }, () => {})
  );
}

function subscribeAdminStreams() {
  state.adminUnsubs.push(
    onSnapshot(collection(db, "orders"), (snap) => {
      state.allOrders = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      if (state.activePortal === "ADMIN") renderAdminPortal();
    }, () => {})
  );

  state.adminUnsubs.push(
    onSnapshot(collection(db, "payments"), (snap) => {
      state.allPayments = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      if (state.activePortal === "ADMIN") renderAdminPortal();
    }, () => {})
  );

  state.adminUnsubs.push(
    onSnapshot(collection(db, "users"), (snap) => {
      state.allUsers = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      if (state.activePortal === "ADMIN") renderAdminPortal();
    }, () => {})
  );

  state.adminUnsubs.push(
    onSnapshot(collection(db, "delivery_personnel"), (snap) => {
      state.allRiders = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      if (state.activePortal === "ADMIN") renderAdminPortal();
    }, () => {})
  );

  state.adminUnsubs.push(
    onSnapshot(collection(db, "admin_notifications"), (snap) => {
      state.adminNotifications = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
    }, () => {})
  );
}

function subscribeRiderStreams(uid) {
  state.riderUnsubs.push(
    onSnapshot(query(collection(db, "orders"), where("riderId", "==", uid)), (snap) => {
      state.riderAssignedOrders = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      if (state.activePortal === "RIDER") renderRiderPortal();
    }, () => {})
  );

  state.riderUnsubs.push(
    onSnapshot(
      query(
        collection(db, "orders"),
        where("status", "==", "READY_FOR_PICKUP"),
        where("eligibleRiderUids", "array-contains", uid)
      ),
      (snap) => {
        state.riderAvailableOrders = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        if (state.activePortal === "RIDER") renderRiderPortal();
      },
      () => {}
    )
  );
}

// ============================================================
// Local Browser Storage Helpers (for Phone-only browser sessions)
// ============================================================
function localOrdersStorageKey() {
  return state.localAccount ? `wudu_web_orders_${state.localAccount.nineDigits}` : "wudu_web_orders_guest";
}

function loadLocalPreviewOrders() {
  if (!state.localAccount) return [];
  try {
    return JSON.parse(localStorage.getItem(localOrdersStorageKey()) || "[]");
  } catch {
    return [];
  }
}

function saveLocalPreviewOrders(list) {
  if (!state.localAccount) return;
  localStorage.setItem(localOrdersStorageKey(), JSON.stringify(list));
}

function loadLocalAddresses() {
  if (!state.localAccount) return [];
  try {
    const saved = JSON.parse(localStorage.getItem(`wudu_web_addr_${state.localAccount.nineDigits}`) || "null");
    if (saved) return saved;
  } catch { /* ignore */ }
  return [
    {
      id: "addr_default",
      label: "Home",
      subCity: "Bole",
      streetDetails: "Near Bole Medhanialem",
      landmark: "Main Road",
      phone: state.localAccount.phoneE164,
      defaultAddress: true,
      latitude: 8.9978,
      longitude: 38.7867
    }
  ];
}

function saveLocalAddresses(list) {
  if (!state.localAccount) return;
  localStorage.setItem(`wudu_web_addr_${state.localAccount.nineDigits}`, JSON.stringify(list));
}

// ============================================================
// Render Orchestration
// ============================================================
function renderAll() {
  renderHeaderAndBanner();
  renderActiveViewVisibility();
  renderMenuView();
  renderOrdersView();
  renderFavoritesView();
  renderAccountView();
  if (state.activePortal === "ADMIN" && state.isAdmin) renderAdminPortal();
  if (state.activePortal === "RIDER" && state.isRider) renderRiderPortal();
  renderFloatingBag();
}

function renderActiveViewVisibility() {
  const subNav = document.getElementById("customerSubNav");
  const quickChips = document.getElementById("quickSearchChips");
  const isCustPortal = state.activePortal === "CUSTOMER";
  subNav.classList.toggle("hidden", !isCustPortal);
  quickChips.classList.toggle("hidden", !isCustPortal);

  document.querySelectorAll(".view-section").forEach((sec) => sec.classList.remove("active"));
  if (state.activePortal === "ADMIN" && state.isAdmin) {
    document.getElementById("view-admin").classList.add("active");
  } else if (state.activePortal === "RIDER" && state.isRider) {
    document.getElementById("view-rider").classList.add("active");
  } else {
    document.getElementById(`view-${state.customerView}`).classList.add("active");
  }

  document.querySelectorAll("#customerSubNav .subnav-tab").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.view === state.customerView);
  });
}

function renderHeaderAndBanner() {
  const cartQty = state.cart.reduce((sum, i) => sum + i.quantity, 0);
  document.getElementById("cartCountBadge").textContent = cartQty;

  const activeOrders = state.orders.filter((o) => o.status !== "DELIVERED" && o.status !== "CANCELLED").length;
  const activeOrdersBadge = document.getElementById("activeOrdersBadge");
  activeOrdersBadge.textContent = activeOrders;
  activeOrdersBadge.classList.toggle("hidden", activeOrders === 0);

  const favBadge = document.getElementById("favCountBadge");
  favBadge.textContent = state.wishlistIds.size;
  favBadge.classList.toggle("hidden", state.wishlistIds.size === 0);

  // Portal switcher strictly gated
  const portalBtn = document.getElementById("portalSwitcherBtn");
  const hasPortalOptions = state.isAdmin || state.isRider;
  portalBtn.classList.toggle("hidden", !hasPortalOptions);
  if (hasPortalOptions) {
    document.getElementById("portalLabel").textContent =
      state.activePortal === "ADMIN" ? "Admin Portal" : state.activePortal === "RIDER" ? "Rider Portal" : "Customer";
  }

  // Notifications
  const notifBtn = document.getElementById("notifBtn");
  notifBtn.classList.toggle("hidden", !isCloudConnected());
  const unread = state.notifications.filter((n) => !n.read).length;
  const notifBadge = document.getElementById("notifBadge");
  notifBadge.textContent = unread;
  notifBadge.classList.toggle("hidden", unread === 0);

  // Account button
  const accountText = document.getElementById("accountBtnText");
  if (state.firebaseUser) {
    accountText.textContent = state.userProfile?.displayName || state.firebaseUser.displayName || "My Account";
  } else if (state.localAccount) {
    accountText.textContent = `${state.localAccount.fullName} (Browser)`;
  } else {
    accountText.textContent = "Sign In / Register";
  }

  // Hero Auth CTA visibility
  const heroAuthCta = document.getElementById("heroAuthCta");
  heroAuthCta.classList.toggle("hidden", isAuthenticatedForOrdering());

  // Session Banner
  const bannerEl = document.getElementById("sessionBanner");
  if (state.firebaseUser) {
    const pendingRiderPickups = state.isRider
      ? state.riderAvailableOrders.filter((o) => !state.riderAssignedOrders.some((a) => a.id === o.id)).length +
        state.riderAssignedOrders.filter((o) => o.status === "READY_FOR_PICKUP").length
      : 0;
    bannerEl.innerHTML = `
      <div class="banner-box connected">
        <span>✅ <strong>Live Cloud Connected</strong> as ${esc(state.userProfile?.displayName || state.firebaseUser.email)} — Orders sync in real time with Wudu Cafe Kitchen &amp; Android App.</span>
        <div style="display:flex; gap:8px; flex-wrap:wrap;">
          ${pendingRiderPickups > 0 && state.activePortal !== "RIDER" ? `<button type="button" class="btn btn-sm btn-rider" id="bannerGoRiderBtn">🚴 ${pendingRiderPickups} Pickup Ready — Open Rider Portal</button>` : ""}
          ${state.isAdmin || state.isRider ? `<button type="button" class="btn btn-sm btn-secondary" id="bannerSwitchPortalBtn">Switch Portal</button>` : ""}
        </div>
      </div>
    `;
    const goRid = document.getElementById("bannerGoRiderBtn");
    if (goRid) goRid.onclick = () => { state.activePortal = "RIDER"; renderAll(); };
    const swBtn = document.getElementById("bannerSwitchPortalBtn");
    if (swBtn) swBtn.onclick = openPortalSwitcherModal;
  } else if (state.localAccount) {
    bannerEl.innerHTML = `
      <div class="banner-box">
        <span>📱 Signed in with phone <strong>${esc(state.localAccount.phoneE164)}</strong> (Browser mode). Connect Google for live kitchen &amp; rider sync.</span>
        <button type="button" class="btn btn-sm btn-primary" id="bannerGoogleSyncBtn">Connect Google Account</button>
      </div>
    `;
    document.getElementById("bannerGoogleSyncBtn").onclick = triggerGoogleSignIn;
  } else {
    bannerEl.innerHTML = `
      <div class="banner-box">
        <span>☕ <strong>Menu Preview:</strong> Feel free to browse and add items to your bag. <strong>Create an account or sign in</strong> when you are ready to place an order.</span>
        <button type="button" class="btn btn-sm btn-primary" id="bannerCreateAccountBtn">Create Account</button>
      </div>
    `;
    document.getElementById("bannerCreateAccountBtn").onclick = () => openAuthModal("signup", false);
  }
}

function renderFloatingBag() {
  const bar = document.getElementById("floatingBagBar");
  const totalQty = state.cart.reduce((s, i) => s + i.quantity, 0);
  const subtotal = state.cart.reduce((s, i) => s + i.product.priceEtb * i.quantity, 0);
  const show = state.activePortal === "CUSTOMER" && state.customerView === "menu" && totalQty > 0;
  bar.classList.toggle("hidden", !show);
  if (show) {
    document.getElementById("floatingBagCount").textContent = totalQty;
    document.getElementById("floatingBagTotal").textContent = fmtEtb(subtotal);
  }
}

// ============================================================
// Menu View
// ============================================================
function renderMenuView() {
  const activePromo = state.promotions.find((p) => p.active !== false);
  const heroPromoBadge = document.getElementById("heroPromoBadge");
  if (activePromo) {
    heroPromoBadge.textContent = `${activePromo.code} • ${activePromo.discountPercent}% OFF`;
  }

  // Promos row
  const promoRow = document.getElementById("promoCardsRow");
  promoRow.innerHTML = state.promotions
    .filter((p) => p.active !== false)
    .map((p) => `
      <div class="promo-card">
        <span aria-hidden="true">🏷️</span>
        <div>
          <strong>${esc(p.code)} • ${p.discountPercent}% OFF</strong>
          <span>${esc(p.title)} (Min ${fmtEtb(p.minOrderEtb)})</span>
        </div>
      </div>
    `).join("");

  // Category chips
  const catBar = document.getElementById("categoryChips");
  catBar.innerHTML = `
    <button type="button" class="cat-chip ${state.selectedCategoryId === null ? "active" : ""}" data-cat="">All Menu</button>
    ${state.categories.map((c) => `
      <button type="button" class="cat-chip ${state.selectedCategoryId === c.id ? "active" : ""}" data-cat="${esc(c.id)}">${esc(c.name)}</button>
    `).join("")}
  `;
  catBar.querySelectorAll(".cat-chip").forEach((chip) => {
    chip.onclick = () => {
      state.selectedCategoryId = chip.dataset.cat || null;
      renderMenuView();
    };
  });

  // Featured row (hide when searching or filtered)
  const featuredSection = document.getElementById("featuredSection");
  const showFeatured = !state.searchQuery.trim() && !state.selectedCategoryId;
  featuredSection.classList.toggle("hidden", !showFeatured);
  if (showFeatured) {
    const featured = state.products.filter((p) => p.featured || (p.ratingAvg || 0) >= 4.8).slice(0, 4);
    document.getElementById("featuredRow").innerHTML = featured.map(renderProductCardHtml).join("");
    bindProductCardEvents(document.getElementById("featuredRow"));
  }

  // Filtered catalog
  const q = state.searchQuery.trim().toLowerCase();
  const filtered = state.products.filter((p) => {
    const matchCat = !state.selectedCategoryId || p.categoryId === state.selectedCategoryId;
    const matchQuery = !q ||
      (p.name || "").toLowerCase().includes(q) ||
      (p.description || "").toLowerCase().includes(q) ||
      (p.categoryName || "").toLowerCase().includes(q);
    return matchCat && matchQuery;
  });

  const catName = state.selectedCategoryId
    ? (state.categories.find((c) => c.id === state.selectedCategoryId)?.name || "Menu")
    : "All Cafe Menu";
  document.getElementById("catalogHeading").textContent = q ? `Results for "${state.searchQuery.trim()}"` : catName;
  document.getElementById("catalogCount").textContent = `${filtered.length} items`;

  const grid = document.getElementById("catalogGrid");
  if (!filtered.length) {
    grid.innerHTML = `<div class="empty-state">No dishes match your filter. Clear search or choose another category.</div>`;
  } else {
    grid.innerHTML = filtered.map(renderProductCardHtml).join("");
    bindProductCardEvents(grid);
  }
}

function renderProductCardHtml(product) {
  const inCartQty = state.cart
    .filter((c) => c.product.id === product.id)
    .reduce((s, c) => s + c.quantity, 0);
  const fav = state.wishlistIds.has(product.id);
  const keyClass = `key-${esc(product.imageKey || "coffee")}`;

  return `
    <article class="product-card" data-product-id="${esc(product.id)}">
      <div class="product-thumb ${keyClass}" data-action="detail">
        ${productImageMarkup(product)}
        <span class="cat-pill-overlay">${esc(product.categoryName || "Menu")}</span>
        <button type="button" class="wishlist-fab" data-action="fav" aria-label="Toggle favorite">
          ${fav ? "❤️" : "🤍"}
        </button>
      </div>
      <div class="product-body">
        <div class="product-title-row">
          <div class="product-title" data-action="detail">${esc(product.name)}</div>
        </div>
        <div class="product-meta">
          <span>⭐ ${Number(product.ratingAvg || 4.8).toFixed(1)} (${product.ratingCount || 1})</span>
          <span>•</span>
          <span>⏱ ${product.prepTimeMinutes || 10} min</span>
        </div>
        <p class="product-desc">${esc(product.description)}</p>
        <div class="product-footer">
          <span class="price-tag">${fmtEtb(product.priceEtb)}</span>
          ${inCartQty > 0 ? `
            <div class="qty-stepper">
              <button type="button" data-action="dec" aria-label="Decrease">−</button>
              <span>${inCartQty}</span>
              <button type="button" data-action="inc" aria-label="Increase">+</button>
            </div>
          ` : `
            <button type="button" class="btn btn-primary btn-sm" data-action="add">+ Add</button>
          `}
        </div>
      </div>
    </article>
  `;
}

function bindProductCardEvents(container) {
  container.querySelectorAll(".product-card").forEach((card) => {
    const prodId = card.dataset.productId;
    const product = state.products.find((p) => p.id === prodId);
    if (!product) return;

    card.querySelectorAll('[data-action="detail"]').forEach((el) => {
      el.onclick = () => openProductDetailModal(product);
    });
    const favBtn = card.querySelector('[data-action="fav"]');
    if (favBtn) favBtn.onclick = (e) => { e.stopPropagation(); toggleWishlist(product); };
    const addBtn = card.querySelector('[data-action="add"]');
    if (addBtn) addBtn.onclick = () => addToCart(product, 1, "");
    const incBtn = card.querySelector('[data-action="inc"]');
    if (incBtn) incBtn.onclick = () => addToCart(product, 1, "");
    const decBtn = card.querySelector('[data-action="dec"]');
    if (decBtn) decBtn.onclick = () => updateCartQty(product.id, -1);
  });
}

// ============================================================
// Cart, Wishlist & Guest Order Gate
// ============================================================
function addToCart(product, qty = 1, notes = "") {
  const cleanNotes = String(notes || "").trim();
  const existing = state.cart.find((c) => c.product.id === product.id && c.notes === cleanNotes);
  if (existing) {
    existing.quantity = Math.min(25, existing.quantity + qty);
  } else {
    state.cart.push({ product, quantity: Math.min(25, Math.max(1, qty)), notes: cleanNotes });
  }
  persistCart();
  renderHeaderAndBanner();
  renderMenuView();
  renderFloatingBag();
  toast(`Added ${product.name} to bag`);
}

function updateCartQty(productId, delta, exactNotes = null) {
  const idx = state.cart.findIndex((c) =>
    c.product.id === productId && (exactNotes === null || c.notes === exactNotes)
  );
  if (idx < 0) return;
  const next = state.cart[idx].quantity + delta;
  if (next <= 0) state.cart.splice(idx, 1);
  else state.cart[idx].quantity = Math.min(25, next);
  persistCart();
  renderHeaderAndBanner();
  renderMenuView();
  renderFloatingBag();
  if (!document.getElementById("cartDrawer").classList.contains("hidden")) {
    renderCartDrawer();
  }
}

async function toggleWishlist(product) {
  const saved = state.wishlistIds.has(product.id);
  if (saved) state.wishlistIds.delete(product.id);
  else state.wishlistIds.add(product.id);
  persistWishlist();
  renderHeaderAndBanner();
  renderMenuView();
  renderFavoritesView();

  if (isCloudConnected()) {
    try {
      const ref = doc(db, "users", state.firebaseUser.uid, "wishlist", product.id);
      if (saved) await deleteDoc(ref);
      else {
        await setDoc(ref, {
          productId: product.id,
          productName: product.name,
          categoryName: product.categoryName || "Menu",
          priceEtb: Number(product.priceEtb || 1),
          imageKey: product.imageKey || "coffee",
          createdAt: serverTimestamp()
        });
      }
    } catch (e) {
      console.warn("Wishlist sync:", e);
    }
  }
}

function requireAccountBeforeOrdering() {
  if (isAuthenticatedForOrdering()) return true;
  openGuestOrderPromptModal();
  return false;
}

function openGuestOrderPromptModal() {
  openModal("Create Account to Order", `
    <p style="margin-top:0">
      You can browse the menu and pick items on <strong>Home</strong>, but you must <strong>create an account</strong> before placing an order.
    </p>
    <div style="display:flex; flex-wrap:wrap; gap:10px; margin-top:16px;">
      <button type="button" class="btn btn-primary" id="promptCreateBtn">Create Account</button>
      <button type="button" class="btn btn-secondary" id="promptLoginBtn">Log In</button>
      <button type="button" class="btn btn-secondary" id="promptCancelBtn">Cancel</button>
    </div>
  `);
  document.getElementById("promptCreateBtn").onclick = () => openAuthModal("signup", true);
  document.getElementById("promptLoginBtn").onclick = () => openAuthModal("login", true);
  document.getElementById("promptCancelBtn").onclick = closeModal;
}

function openProductDetailModal(product) {
  let qty = 1;
  openModal(product.name, `
    <div style="display:grid; gap:14px;">
      <div class="product-thumb key-${esc(product.imageKey || "coffee")}" style="border-radius:16px; height:190px; cursor:default;">
        ${productImageMarkup(product)}
        <span class="cat-pill-overlay">${esc(product.categoryName || "Menu")}</span>
      </div>
      <div class="product-meta">
        <span>⭐ ${Number(product.ratingAvg || 4.8).toFixed(1)} (${product.ratingCount || 1} reviews)</span>
        <span>•</span>
        <span>⏱ ${product.prepTimeMinutes || 10} min prep</span>
        <span>•</span>
        <strong class="price-tag">${fmtEtb(product.priceEtb)}</strong>
      </div>
      <p style="margin:0; color:var(--text-muted);">${esc(product.description)}</p>
      <div class="field">
        <label for="detailNotesInput">Special Instructions (Optional)</label>
        <input id="detailNotesInput" type="text" maxlength="120" placeholder="e.g. extra hot, less sugar, no chili" />
      </div>
      <div style="display:flex; align-items:center; justify-content:space-between; gap:12px; flex-wrap:wrap;">
        <div class="qty-stepper">
          <button type="button" id="detailDecBtn">−</button>
          <span id="detailQtyVal">1</span>
          <button type="button" id="detailIncBtn">+</button>
        </div>
        <div style="display:flex; gap:8px; flex-wrap:wrap;">
          <button type="button" class="btn btn-secondary" id="detailAddBtn">Add to Bag</button>
          <button type="button" class="btn btn-primary" id="detailBuyBtn">Buy Now</button>
        </div>
      </div>
    </div>
  `);
  document.getElementById("detailDecBtn").onclick = () => {
    qty = Math.max(1, qty - 1);
    document.getElementById("detailQtyVal").textContent = qty;
  };
  document.getElementById("detailIncBtn").onclick = () => {
    qty = Math.min(25, qty + 1);
    document.getElementById("detailQtyVal").textContent = qty;
  };
  document.getElementById("detailAddBtn").onclick = () => {
    const notes = document.getElementById("detailNotesInput").value;
    addToCart(product, qty, notes);
    closeModal();
  };
  document.getElementById("detailBuyBtn").onclick = () => {
    const notes = document.getElementById("detailNotesInput").value;
    addToCart(product, qty, notes);
    closeModal();
    if (requireAccountBeforeOrdering()) {
      openCartDrawer();
    }
  };
}

// ============================================================
// Cart Drawer & Smart Checkout
// ============================================================
function openCartDrawer() {
  if (!requireAccountBeforeOrdering()) return;
  document.getElementById("cartDrawerBackdrop").classList.remove("hidden");
  document.getElementById("cartDrawer").classList.remove("hidden");
  renderCartDrawer();
}

function closeCartDrawer() {
  document.getElementById("cartDrawerBackdrop").classList.add("hidden");
  document.getElementById("cartDrawer").classList.add("hidden");
}

function renderCartDrawer() {
  const body = document.getElementById("cartDrawerBody");
  if (!state.cart.length) {
    body.innerHTML = `<div class="empty-state">Your bag is empty. Add delicious food from the menu!</div>`;
    return;
  }

  const subtotal = state.cart.reduce((s, c) => s + c.product.priceEtb * c.quantity, 0);
  const deliveryFee = 55;
  const discount = state.appliedPromo && subtotal >= (state.appliedPromo.minOrderEtb || 0)
    ? Math.round(subtotal * ((state.appliedPromo.discountPercent || 0) / 100))
    : 0;
  const total = Math.max(deliveryFee, subtotal + deliveryFee - discount);

  const defaultAddr = state.addresses.find((a) => a.defaultAddress) || state.addresses[0] || {};
  const custName = state.userProfile?.displayName || state.firebaseUser?.displayName || state.localAccount?.fullName || "";
  const custPhone = state.userProfile?.phone || state.localAccount?.phoneE164 || defaultAddr.phone || "";

  let selectedPay = "TELEBIRR";
  let capturedLat = defaultAddr.latitude || 8.9978;
  let capturedLng = defaultAddr.longitude || 38.7867;

  body.innerHTML = `
    <div class="stack-list" style="margin-bottom:16px;">
      ${state.cart.map((item, idx) => `
        <div class="card" style="padding:12px;">
          <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:10px;">
            <div style="min-width:0; flex:1 1 160px;">
              <strong>${esc(item.product.name)}</strong>
              ${item.notes ? `<div style="font-size:0.78rem; color:var(--text-muted)">Note: ${esc(item.notes)}</div>` : ""}
              <div style="font-size:0.84rem; color:var(--terracotta); font-weight:700;">${fmtEtb(item.product.priceEtb * item.quantity)}</div>
            </div>
            <div class="qty-stepper">
              <button type="button" data-cart-dec="${idx}">−</button>
              <span>${item.quantity}</span>
              <button type="button" data-cart-inc="${idx}">+</button>
            </div>
          </div>
        </div>
      `).join("")}
    </div>

    <div style="display:flex; flex-wrap:wrap; gap:8px; margin-bottom:12px;">
      <input id="promoInput" type="text" placeholder="Promo code (e.g. WUDU10)" value="${esc(state.appliedPromo?.code || "")}" style="flex:1 1 160px; min-width:0; padding:10px; border-radius:10px; border:1px solid var(--warm-border);" />
      <button type="button" id="applyPromoBtn" class="btn btn-secondary btn-sm">Apply</button>
    </div>

    <div class="card" style="padding:14px; margin-bottom:16px;">
      <div class="summary-row"><span>Subtotal</span><span>${fmtEtb(subtotal)}</span></div>
      <div class="summary-row"><span>Delivery Fee</span><span>${fmtEtb(deliveryFee)}</span></div>
      ${discount > 0 ? `<div class="summary-row" style="color:var(--sage);"><span>Promo (${esc(state.appliedPromo.code)})</span><span>−${fmtEtb(discount)}</span></div>` : ""}
      <hr class="divider" />
      <div class="summary-row total"><span>Total</span><span>${fmtEtb(total)}</span></div>
    </div>

    <h4 style="margin-bottom:10px;">Delivery &amp; Payment Details</h4>
    ${!isCloudConnected() ? `
      <div class="banner-box" style="margin-bottom:12px; font-size:0.82rem;">
        <span>Browser-only phone session: orders save locally in this browser. <strong>Sign in with Google</strong> to send orders live to Wudu Cafe Kitchen &amp; Android Riders.</span>
      </div>
    ` : ""}
    <form id="checkoutForm">
      <div class="field"><label>Full Name</label><input id="coName" required value="${esc(custName)}" /></div>
      <div class="field"><label>Phone Number</label><input id="coPhone" required placeholder="+2519..." value="${esc(custPhone)}" /></div>
      <div class="field"><label>Sub-City</label><input id="coSubCity" required value="${esc(defaultAddr.subCity || "Bole")}" /></div>
      <div class="field"><label>Street Details</label><input id="coStreet" required placeholder="Building / Street / Floor" value="${esc(defaultAddr.streetDetails || "")}" /></div>
      <div class="field"><label>Landmark (Optional)</label><input id="coLandmark" value="${esc(defaultAddr.landmark || "")}" /></div>
      <div style="margin-bottom:12px; display:flex; flex-wrap:wrap; align-items:center; justify-content:space-between; gap:8px;">
        <span id="coGpsLabel" style="font-size:0.78rem; color:var(--text-muted); min-width:0; flex:1 1 180px;">📍 Pin: ${capturedLat.toFixed(4)}, ${capturedLng.toFixed(4)}</span>
        <button type="button" id="coPinGpsBtn" class="btn btn-secondary btn-sm">Use My GPS</button>
      </div>

      <label style="display:block; font-size:0.82rem; font-weight:700; margin-bottom:6px;">Payment Method</label>
      <div id="coPaymentChoices">
        ${Object.values(PAYMENT_METHODS).map((pm) => `
          <div class="payment-option ${pm.key === selectedPay ? "selected" : ""}" data-pm="${pm.key}">
            <strong>${esc(pm.name)}</strong> — <span style="font-size:0.82rem;">${esc(pm.accountNumber)}</span>
            <div class="payment-instructions">${esc(pm.instructions)}</div>
          </div>
        `).join("")}
      </div>

      <div class="field"><label id="coPayerAccLabel">${selectedPay === "CBE" ? "Your CBE Transfer Account" : "Your Payer Phone / Account"}</label><input id="coPayerAcc" required placeholder="${selectedPay === "CBE" ? "Your CBE account number" : "09... or CBE account"}" value="${esc(custPhone)}" /></div>
      <div class="field"><label>Transaction Reference ID</label><input id="coPayRef" required minlength="3" placeholder="e.g. TXN88412 or FT2412..." /></div>
      <div class="field"><label>Order Notes (Optional)</label><textarea id="coNotes" rows="2" placeholder="Gate code, spice level..."></textarea></div>

      <button type="submit" id="confirmOrderBtn" class="btn btn-primary" style="width:100%;">Confirm Order • ${fmtEtb(total)}</button>
    </form>
  `;

  body.querySelectorAll("[data-cart-dec]").forEach((b) => {
    b.onclick = () => {
      const item = state.cart[Number(b.dataset.cartDec)];
      if (item) updateCartQty(item.product.id, -1, item.notes);
    };
  });
  body.querySelectorAll("[data-cart-inc]").forEach((b) => {
    b.onclick = () => {
      const item = state.cart[Number(b.dataset.cartInc)];
      if (item) updateCartQty(item.product.id, 1, item.notes);
    };
  });

  document.getElementById("applyPromoBtn").onclick = () => {
    const code = document.getElementById("promoInput").value.trim().toUpperCase();
    const match = state.promotions.find((p) => p.code.toUpperCase() === code && p.active !== false);
    if (match) {
      state.appliedPromo = match;
      toast(`Promo ${match.code} (${match.discountPercent}% OFF) applied!`);
      renderCartDrawer();
    } else {
      toast("Promo code not found. Try WUDU10.");
    }
  };

  body.querySelectorAll(".payment-option").forEach((opt) => {
    opt.onclick = () => {
      selectedPay = opt.dataset.pm;
      body.querySelectorAll(".payment-option").forEach((el) => el.classList.toggle("selected", el.dataset.pm === selectedPay));
      const lbl = document.getElementById("coPayerAccLabel");
      const inp = document.getElementById("coPayerAcc");
      if (lbl) lbl.textContent = selectedPay === "CBE" ? "Your CBE Transfer Account" : "Your Payer Phone / Account";
      if (inp) inp.placeholder = selectedPay === "CBE" ? "Your CBE account number" : "09... or CBE account";
    };
  });

  document.getElementById("coPinGpsBtn").onclick = () => {
    if (!navigator.geolocation) {
      toast("Browser GPS not supported");
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        capturedLat = pos.coords.latitude;
        capturedLng = pos.coords.longitude;
        document.getElementById("coGpsLabel").textContent = `📍 Pin: ${capturedLat.toFixed(4)}, ${capturedLng.toFixed(4)}`;
        toast("GPS location pinned!");
      },
      () => toast("Could not get GPS permission")
    );
  };

  document.getElementById("checkoutForm").onsubmit = async (e) => {
    e.preventDefault();
    if (!requireAccountBeforeOrdering()) return;

    const btn = document.getElementById("confirmOrderBtn");
    btn.disabled = true;
    btn.textContent = "Placing Order...";

    const name = document.getElementById("coName").value.trim().slice(0, 80);
    const phone = document.getElementById("coPhone").value.trim().slice(0, 25);
    const subCity = document.getElementById("coSubCity").value.trim().slice(0, 60);
    const street = document.getElementById("coStreet").value.trim().slice(0, 160);
    const landmark = document.getElementById("coLandmark").value.trim().slice(0, 160);
    const payerAcc = document.getElementById("coPayerAcc").value.trim().slice(0, 40);
    const payRef = document.getElementById("coPayRef").value.trim().slice(0, 60);
    const notes = document.getElementById("coNotes").value.trim().slice(0, 300);

    try {
      const orderNum = `WUDU-${Math.floor(1000 + Math.random() * 9000)}`;
      if (isCloudConnected()) {
        const uid = state.firebaseUser.uid;
        const orderRef = doc(collection(db, "orders"));
        const paymentRef = doc(collection(db, "payments"));
        const custNotifRef = doc(collection(db, "users", uid, "notifications"));
        const adminNotifRef = doc(collection(db, "admin_notifications"));

        const itemsPayload = state.cart.slice(0, 30).map((ci) => ({
          productId: ci.product.id,
          productName: String(ci.product.name).slice(0, 80),
          unitPriceEtb: Number(ci.product.priceEtb),
          quantity: Number(ci.quantity),
          lineTotalEtb: Number(ci.product.priceEtb * ci.quantity),
          notes: String(ci.notes || "").slice(0, 120)
        }));

        const batch = writeBatch(db);
        batch.set(orderRef, {
          orderNumber: orderNum,
          customerId: uid,
          customerName: name || "Wudu Guest",
          customerPhone: phone,
          deliveryAddressLabel: "Web Delivery",
          deliverySubCity: subCity || "Addis Ababa",
          deliveryStreetDetails: street,
          deliveryLandmark: landmark,
          items: itemsPayload,
          subtotalEtb: Number(subtotal),
          deliveryFeeEtb: Number(deliveryFee),
          discountEtb: Number(discount),
          promoCode: state.appliedPromo?.code || "",
          totalEtb: Number(total),
          paymentMethod: selectedPay,
          paymentReference: payRef,
          paymentStatus: "PENDING_VERIFICATION",
          status: "PENDING",
          riderId: "",
          riderName: "",
          riderVehicle: "",
          eligibleRiderUids: [],
          notes,
          reviewed: false,
          cafeLat: 9.005401,
          cafeLng: 38.763611,
          deliveryLat: capturedLat,
          deliveryLng: capturedLng,
          riderLat: 0.0,
          riderLng: 0.0,
          locationSharedToRider: false,
          customerConfirmedDelivery: false,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });

        batch.set(paymentRef, {
          orderId: orderRef.id,
          orderNumber: orderNum,
          customerId: uid,
          customerName: name || "Wudu Guest",
          method: selectedPay,
          transactionRef: payRef,
          payerAccount: payerAcc,
          amountEtb: Number(total),
          status: "PENDING_VERIFICATION",
          verifiedBy: "",
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });

        batch.set(custNotifRef, {
          title: `Order ${orderNum} Received`,
          message: `We received your ${PAYMENT_METHODS[selectedPay].name} payment ref (${payRef}). Admin will confirm shortly.`,
          orderId: orderRef.id,
          orderStatus: "PENDING",
          targetPortal: "CUSTOMER",
          read: false,
          createdAt: serverTimestamp()
        });

        batch.set(adminNotifRef, {
          title: `New Web Order ${orderNum} (${fmtEtb(total)})`,
          message: `${name} ordered via ${PAYMENT_METHODS[selectedPay].name} (Ref: ${payRef}).`,
          orderId: orderRef.id,
          orderStatus: "PENDING",
          eventType: "ORDER_PLACED",
          senderId: uid,
          senderRole: "CUSTOMER",
          targetPortal: "ADMIN",
          read: false,
          createdAt: serverTimestamp()
        });

        await batch.commit();
      } else {
        const localOrder = {
          id: `local_ord_${Date.now()}`,
          orderNumber: orderNum,
          customerId: `local_${state.localAccount.nineDigits}`,
          customerName: name,
          customerPhone: phone,
          deliverySubCity: subCity,
          deliveryStreetDetails: street,
          deliveryLandmark: landmark,
          items: state.cart.map((ci) => ({
            productId: ci.product.id,
            productName: ci.product.name,
            unitPriceEtb: ci.product.priceEtb,
            quantity: ci.quantity,
            lineTotalEtb: ci.product.priceEtb * ci.quantity,
            notes: ci.notes
          })),
          subtotalEtb: subtotal,
          deliveryFeeEtb: deliveryFee,
          discountEtb: discount,
          totalEtb: total,
          paymentMethod: selectedPay,
          paymentReference: payRef,
          paymentStatus: "PENDING_VERIFICATION",
          status: "CONFIRMED",
          deliveryLat: capturedLat,
          deliveryLng: capturedLng,
          customerConfirmedDelivery: false,
          reviewed: false,
          createdAt: Date.now()
        };
        state.orders = [localOrder, ...state.orders];
        saveLocalPreviewOrders(state.orders);
      }

      state.cart = [];
      state.appliedPromo = null;
      persistCart();
      closeCartDrawer();
      state.customerView = "orders";
      renderAll();
      toast(`Order ${orderNum} placed successfully!`);
    } catch (err) {
      console.error("Order failed:", err);
      toast(err.message || "Could not place order. Please check your details.");
      btn.disabled = false;
      btn.textContent = `Confirm Order • ${fmtEtb(total)}`;
    }
  };
}

// ============================================================
// Orders, Favorites & Account Views
// ============================================================
function renderOrdersView() {
  const container = document.getElementById("ordersContainer");
  if (!isAuthenticatedForOrdering()) {
    container.innerHTML = `
      <div class="empty-state">
        <h3>Sign in to view &amp; track your orders</h3>
        <p>Create an account or log in to place orders and watch live kitchen &amp; rider updates.</p>
        <button type="button" class="btn btn-primary" id="ordersSignInBtn">Create Account / Log In</button>
      </div>
    `;
    document.getElementById("ordersSignInBtn").onclick = () => openAuthModal("signup", false);
    return;
  }

  if (!state.orders.length) {
    container.innerHTML = `<div class="empty-state">You have no orders yet. Browse the menu and place your first order!</div>`;
    return;
  }

  container.innerHTML = state.orders.map((order) => {
    const stepIdx = ORDER_STEPS.findIndex((s) => s.key === order.status);
    const itemsList = (order.items || []).map((i) => `${i.quantity}x ${esc(i.productName)}`).join(", ");
    const mapHref = order.deliveryLat
      ? `https://www.google.com/maps/search/?api=1&query=${order.deliveryLat},${order.deliveryLng}`
      : "";

    return `
      <article class="card" data-order-id="${esc(order.id)}">
        <div style="display:flex; justify-content:space-between; flex-wrap:wrap; gap:8px; align-items:center;">
          <div style="min-width:0; flex:1 1 180px;">
            <strong style="font-size:1.1rem;">${esc(order.orderNumber)}</strong>
            <span style="font-size:0.82rem; color:var(--text-muted); margin-left:8px;">${fmtDate(order.createdAt)}</span>
          </div>
          <div style="display:flex; flex-wrap:wrap; gap:6px; align-items:center;">
            <span class="status-badge status-${esc(order.paymentStatus)}">${esc(order.paymentMethod)} • ${esc(order.paymentStatus)}</span>
            <span class="status-badge status-${esc(order.status)}">${esc(order.status)}</span>
          </div>
        </div>

        ${order.status !== "CANCELLED" ? `
          <div class="timeline">
            ${ORDER_STEPS.map((st, idx) => `
              <div class="timeline-step ${idx < stepIdx ? "done" : idx === stepIdx ? "current" : ""}">
                ${esc(st.label)}
              </div>
            `).join("")}
          </div>
        ` : ""}

        <p style="margin:6px 0;"><strong>Items:</strong> ${itemsList}</p>
        <p style="margin:4px 0; font-size:0.88rem; color:var(--text-muted);">
          📍 ${esc(order.deliverySubCity)} — ${esc(order.deliveryStreetDetails)}
          ${mapHref ? ` • <a href="${mapHref}" target="_blank" rel="noopener">View on Map ↗</a>` : ""}
        </p>
        ${order.riderName ? `<p style="margin:4px 0; font-size:0.88rem;">🚴 Rider: <strong>${esc(order.riderName)}</strong> (${esc(order.riderVehicle || "Delivery")})</p>` : ""}
        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:10px; margin-top:10px;">
          <strong class="price-tag">Total: ${fmtEtb(order.totalEtb)}</strong>
          <div style="display:flex; gap:8px; flex-wrap:wrap;">
            ${order.status === "PENDING" ? `<button type="button" class="btn btn-danger btn-sm" data-ord-cancel="${esc(order.id)}">Cancel Order</button>` : ""}
            ${(order.status === "OUT_FOR_DELIVERY" || (order.status === "DELIVERED" && !order.customerConfirmedDelivery)) ? `
              <button type="button" class="btn btn-success btn-sm" data-ord-confirm="${esc(order.id)}">✓ Confirm Delivery Received</button>
            ` : ""}
            ${order.status === "DELIVERED" && !order.reviewed ? `<button type="button" class="btn btn-gold btn-sm" data-ord-review="${esc(order.id)}">★ Leave Review</button>` : ""}
            <button type="button" class="btn btn-secondary btn-sm" data-ord-reorder="${esc(order.id)}">Reorder</button>
          </div>
        </div>
      </article>
    `;
  }).join("");

  container.querySelectorAll("[data-ord-cancel]").forEach((b) => {
    b.onclick = () => cancelOrder(b.dataset.ordCancel);
  });
  container.querySelectorAll("[data-ord-confirm]").forEach((b) => {
    b.onclick = () => confirmOrderDelivered(b.dataset.ordConfirm);
  });
  container.querySelectorAll("[data-ord-review]").forEach((b) => {
    b.onclick = () => openReviewModal(b.dataset.ordReview);
  });
  container.querySelectorAll("[data-ord-reorder]").forEach((b) => {
    b.onclick = () => {
      const ord = state.orders.find((o) => o.id === b.dataset.ordReorder);
      if (!ord) return;
      (ord.items || []).forEach((oi) => {
        const prod = state.products.find((p) => p.id === oi.productId);
        if (prod) addToCart(prod, oi.quantity || 1, oi.notes || "");
      });
      openCartDrawer();
    };
  });
}

async function cancelOrder(orderId) {
  if (!isCloudConnected()) {
    state.orders = state.orders.map((o) => o.id === orderId ? { ...o, status: "CANCELLED" } : o);
    saveLocalPreviewOrders(state.orders);
    renderOrdersView();
    return;
  }
  await updateDoc(doc(db, "orders", orderId), { status: "CANCELLED", updatedAt: serverTimestamp() });
  toast("Order cancelled");
}

async function confirmOrderDelivered(orderId) {
  if (!isCloudConnected()) {
    state.orders = state.orders.map((o) =>
      o.id === orderId ? { ...o, status: "DELIVERED", customerConfirmedDelivery: true } : o
    );
    saveLocalPreviewOrders(state.orders);
    renderOrdersView();
    toast("Thank you! Delivery confirmed.");
    return;
  }
  await updateDoc(doc(db, "orders", orderId), {
    status: "DELIVERED",
    customerConfirmedDelivery: true,
    updatedAt: serverTimestamp()
  });
  toast("Thank you! Delivery confirmed.");
}

function openReviewModal(orderId) {
  const ord = state.orders.find((o) => o.id === orderId);
  if (!ord) return;
  openModal(`Review ${ord.orderNumber}`, `
    <form id="reviewForm">
      <div class="field">
        <label>Rating (1 to 5)</label>
        <select id="revRating">
          <option value="5">★★★★★ (5 - Excellent)</option>
          <option value="4">★★★★ (4 - Very Good)</option>
          <option value="3">★★★ (3 - Good)</option>
          <option value="2">★★ (2 - Fair)</option>
          <option value="1">★ (1 - Poor)</option>
        </select>
      </div>
      <div class="field">
        <label>Comment</label>
        <textarea id="revComment" rows="3" required placeholder="How was the food and delivery?"></textarea>
      </div>
      <button type="submit" class="btn btn-primary" style="width:100%;">Submit Review</button>
    </form>
  `);
  document.getElementById("reviewForm").onsubmit = async (e) => {
    e.preventDefault();
    const rating = Number(document.getElementById("revRating").value);
    const comment = document.getElementById("revComment").value.trim();
    if (isCloudConnected()) {
      const batch = writeBatch(db);
      batch.set(doc(collection(db, "reviews")), {
        orderId: ord.id,
        customerId: state.firebaseUser.uid,
        customerName: state.userProfile?.displayName || state.firebaseUser.displayName || "Customer",
        rating,
        comment,
        createdAt: serverTimestamp()
      });
      batch.update(doc(db, "orders", ord.id), { reviewed: true, updatedAt: serverTimestamp() });
      await batch.commit();
    } else {
      state.orders = state.orders.map((o) => o.id === ord.id ? { ...o, reviewed: true } : o);
      saveLocalPreviewOrders(state.orders);
    }
    closeModal();
    renderOrdersView();
    toast("Review submitted! Thank you.");
  };
}

function renderFavoritesView() {
  const favProds = state.products.filter((p) => state.wishlistIds.has(p.id));
  document.getElementById("favHeadingCount").textContent = `${favProds.length} saved`;
  const grid = document.getElementById("favoritesGrid");
  if (!favProds.length) {
    grid.innerHTML = `<div class="empty-state">Tap the heart icon on any dish to save it to your favorites.</div>`;
    return;
  }
  grid.innerHTML = favProds.map(renderProductCardHtml).join("");
  bindProductCardEvents(grid);
}

function renderAccountView() {
  const el = document.getElementById("accountViewContent");
  if (!isAuthenticatedForOrdering()) {
    el.innerHTML = `
      <div class="empty-state">
        <h3>Welcome to Wudu Cafe</h3>
        <p>Create an account or sign in to get your Account ID, save delivery addresses, and order online.</p>
        <button type="button" class="btn btn-primary" id="accOpenAuthBtn">Create Account / Log In</button>
      </div>
    `;
    document.getElementById("accOpenAuthBtn").onclick = () => openAuthModal("signup", false);
    return;
  }

  const uid = state.firebaseUser?.uid || `local_${state.localAccount?.nineDigits}`;
  const displayName = state.userProfile?.displayName || state.firebaseUser?.displayName || state.localAccount?.fullName || "Customer";
  const contact = state.firebaseUser?.email || state.localAccount?.phoneE164 || "";

  el.innerHTML = `
    <div class="portal-header-card" style="background:linear-gradient(135deg, var(--espresso-deep), var(--roast-brown));">
      <div>
        <span class="portal-kicker">${state.firebaseUser ? "GOOGLE CLOUD ACCOUNT" : "BROWSER PHONE ACCOUNT"}</span>
        <h2>${esc(displayName)}</h2>
        <p>${esc(contact)}</p>
        <div class="account-id-box">
          <span><strong>Account ID:</strong> <code id="accIdCode">${esc(uid)}</code></span>
          <button type="button" class="btn btn-sm btn-gold" id="copyAccIdBtn">Copy ID</button>
        </div>
      </div>
      <div style="display:flex; gap:10px; flex-wrap:wrap;">
        <button type="button" class="btn btn-secondary btn-sm" id="accEditProfileBtn">Edit Profile</button>
        ${!state.firebaseUser ? `<button type="button" class="btn btn-gold btn-sm btn-wrap" id="accConnectGoogleBtn">Connect Google for Live Sync &amp; Rider ID</button>` : ""}
        ${(state.isRider && !state.isAdmin) ? `<button type="button" class="btn btn-rider btn-sm" id="accSwitchRiderBtn">Switch to Rider Portal</button>` : ""}
        ${state.isAdmin ? `<button type="button" class="btn btn-admin btn-sm" id="accSwitchAdminBtn">Open Admin Dashboard</button>` : ""}
        <button type="button" class="btn btn-danger btn-sm" id="accSignOutBtn">Sign Out</button>
      </div>
    </div>

    <div class="card">
      <div class="section-header">
        <h3>Saved Delivery Addresses</h3>
        <button type="button" class="btn btn-primary btn-sm" id="addAddrBtn">+ Add Address</button>
      </div>
      <div class="stack-list">
        ${state.addresses.length ? state.addresses.map((a) => `
          <div class="card" style="padding:12px; display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:10px;">
            <div style="min-width:0; flex:1 1 200px;">
              <strong>${esc(a.label)}</strong> • ${esc(a.subCity)}
              <div style="font-size:0.86rem; color:var(--text-muted);">${esc(a.streetDetails)} (${esc(a.phone)})</div>
            </div>
            <button type="button" class="btn btn-secondary btn-sm" data-del-addr="${esc(a.id)}">Remove</button>
          </div>
        `).join("") : `<p style="color:var(--text-muted);">No saved addresses yet.</p>`}
      </div>
    </div>
  `;

  document.getElementById("copyAccIdBtn").onclick = async () => {
    await navigator.clipboard.writeText(uid);
    toast("Account ID copied!");
  };
  document.getElementById("accEditProfileBtn").onclick = () => openEditProfileModal(displayName, contact);
  document.getElementById("accSignOutBtn").onclick = performSignOut;
  const gBtn = document.getElementById("accConnectGoogleBtn");
  if (gBtn) gBtn.onclick = () => triggerGoogleSignIn();
  const rBtn = document.getElementById("accSwitchRiderBtn");
  if (rBtn) rBtn.onclick = () => { state.activePortal = "RIDER"; renderAll(); };
  const aBtn = document.getElementById("accSwitchAdminBtn");
  if (aBtn) aBtn.onclick = () => { state.activePortal = "ADMIN"; renderAll(); };
  document.getElementById("addAddrBtn").onclick = openAddAddressModal;
  el.querySelectorAll("[data-del-addr]").forEach((b) => {
    b.onclick = async () => {
      const id = b.dataset.delAddr;
      if (isCloudConnected()) {
        await deleteDoc(doc(db, "users", state.firebaseUser.uid, "addresses", id));
      } else {
        state.addresses = state.addresses.filter((a) => a.id !== id);
        saveLocalAddresses(state.addresses);
        renderAccountView();
      }
      toast("Address removed");
    };
  });
}

function openAddAddressModal() {
  openModal("Add Delivery Address", `
    <form id="addrForm">
      <div class="field"><label>Label (e.g. Home, Office)</label><input id="addrLabel" required value="Home" /></div>
      <div class="field"><label>Sub-City</label><input id="addrSub" required value="Bole" /></div>
      <div class="field"><label>Street Details</label><input id="addrStreet" required placeholder="Building / Street / Floor" /></div>
      <div class="field"><label>Landmark</label><input id="addrLand" placeholder="Nearby landmark" /></div>
      <div class="field"><label>Phone</label><input id="addrPhone" required placeholder="+2519..." /></div>
      <button type="submit" class="btn btn-primary" style="width:100%;">Save Address</button>
    </form>
  `);
  document.getElementById("addrForm").onsubmit = async (e) => {
    e.preventDefault();
    const label = document.getElementById("addrLabel").value.trim();
    const subCity = document.getElementById("addrSub").value.trim();
    const streetDetails = document.getElementById("addrStreet").value.trim();
    const landmark = document.getElementById("addrLand").value.trim();
    const phone = document.getElementById("addrPhone").value.trim();
    if (isCloudConnected()) {
      await setDoc(doc(collection(db, "users", state.firebaseUser.uid, "addresses")), {
        label, subCity, streetDetails, landmark, phone,
        defaultAddress: state.addresses.length === 0,
        createdAt: serverTimestamp(), updatedAt: serverTimestamp()
      });
    } else {
      state.addresses.push({ id: `addr_${Date.now()}`, label, subCity, streetDetails, landmark, phone, defaultAddress: false });
      saveLocalAddresses(state.addresses);
      renderAccountView();
    }
    closeModal();
    toast("Address saved!");
  };
}

function openEditProfileModal(currentName, currentPhoneOrEmail) {
  const curPhone = state.userProfile?.phone || state.localAccount?.phoneE164 || "";
  openModal("Edit Account Profile", `
    <form id="editProfileForm">
      <div class="field"><label>Full Name</label><input id="epName" required value="${esc(currentName)}" /></div>
      <div class="field"><label>Phone Number</label><input id="epPhone" required placeholder="+2519..." value="${esc(curPhone)}" /></div>
      <button type="submit" class="btn btn-primary" style="width:100%;">Save Changes</button>
    </form>
  `);
  document.getElementById("editProfileForm").onsubmit = async (e) => {
    e.preventDefault();
    const displayName = document.getElementById("epName").value.trim().slice(0, 80);
    const phone = document.getElementById("epPhone").value.trim().slice(0, 25);
    if (isCloudConnected()) {
      await updateDoc(doc(db, "users", state.firebaseUser.uid), {
        displayName,
        phone,
        updatedAt: serverTimestamp()
      });
    } else if (state.localAccount) {
      const updated = { ...state.localAccount, fullName: displayName, phoneE164: phone };
      setActiveLocalAccount(updated);
      const list = loadPhoneAccounts().map((a) => a.nineDigits === updated.nineDigits ? updated : a);
      savePhoneAccounts(list);
    }
    closeModal();
    renderAll();
    toast("Profile updated!");
  };
}

// ============================================================
// Auth Modal (Google Sign-In + Phone/Password Account)
// ============================================================
function renderUnauthorizedDomainHelper() {
  const host = window.location.hostname || "wudineh1447.github.io";
  const firebaseAuthUrl = `https://console.firebase.google.com/project/${firebaseConfig.projectId}/authentication/settings`;
  return `
    <div class="auth-domain-box">
      <strong>One-Time Firebase Domain Setup Required for Google Sign-In</strong>
      <p style="margin:6px 0;">Add this domain once in Firebase Console so Google Sign-In works on your website and syncs live with the Android app:</p>
      <div style="display:flex; gap:8px; align-items:center; flex-wrap:wrap; margin:8px 0;">
        <code style="background:#fff; padding:4px 8px; border-radius:6px; border:1px solid #E2C08D;">${esc(host)}</code>
        <button type="button" class="btn btn-secondary btn-sm" id="copyHostDomainBtn">Copy Domain</button>
        <a class="btn btn-primary btn-sm" href="${esc(firebaseAuthUrl)}" target="_blank" rel="noopener">Open Firebase Settings ↗</a>
      </div>
      <small>Firebase Console → Authentication → Settings → Authorized domains → Add domain → paste <strong>${esc(host)}</strong></small>
    </div>
  `;
}

getRedirectResult(auth).catch((err) => {
  if (err && err.code) {
    console.warn("Redirect sign-in result:", err.code, err.message);
    toast(`Google Sign-In: ${err.code}`);
  }
});

async function triggerGoogleSignIn(domainHelpTargetEl = null) {
  const googleBtn = document.getElementById("modalGoogleBtn");
  if (googleBtn) {
    googleBtn.disabled = true;
    googleBtn.textContent = "Opening Google Sign-In...";
  }
  try {
    await signInWithPopup(auth, googleProvider);
    closeModal();
    toast("Signed in with Google!");
  } catch (err) {
    console.error("Google Sign-In error:", err);
    if (googleBtn) {
      googleBtn.disabled = false;
      googleBtn.textContent = "🌐 Continue with Google (Recommended • Live Kitchen Sync)";
    }
    if (err.code === "auth/unauthorized-domain") {
      const html = renderUnauthorizedDomainHelper();
      if (domainHelpTargetEl) domainHelpTargetEl.innerHTML = html;
      else openModal("Enable Google Sign-In on Website", html);
      const copyBtn = document.getElementById("copyHostDomainBtn");
      if (copyBtn) {
        copyBtn.onclick = async () => {
          await navigator.clipboard.writeText(window.location.hostname);
          toast("Domain copied! Paste it in Firebase Authorized domains.");
        };
      }
      return;
    }

    const fallbackHtml = `
      <div class="auth-domain-box">
        <strong>Google Sign-In Notice (${esc(err.code || "error")})</strong>
        <p style="margin:6px 0;">${esc(err.message || "Popup could not complete.")}</p>
        <button type="button" class="btn btn-primary btn-sm" id="googleRedirectFallbackBtn">Try Redirect Sign-In Instead</button>
      </div>
    `;
    if (domainHelpTargetEl) {
      domainHelpTargetEl.innerHTML = fallbackHtml;
    } else {
      openModal("Google Sign-In", fallbackHtml);
    }
    const redirBtn = document.getElementById("googleRedirectFallbackBtn");
    if (redirBtn) {
      redirBtn.onclick = () => signInWithRedirect(auth, googleProvider);
    }
  }
}

async function performSignOut() {
  setActiveLocalAccount(null);
  if (state.firebaseUser) await signOut(auth);
  state.activePortal = "CUSTOMER";
  state.customerView = "menu";
  renderAll();
  toast("Signed out");
}

function openAuthModal(initialMode = "login", resumeCheckout = false) {
  let mode = initialMode;
  const renderForm = () => {
    openModal(mode === "signup" ? "Create Wudu Cafe Account" : "Sign In to Wudu Cafe", `
      <div style="display:flex; flex-wrap:wrap; gap:8px; margin-bottom:14px;">
        <button type="button" id="tabAuthLogin" class="btn btn-sm ${mode === "login" ? "btn-primary" : "btn-secondary"}" style="flex:1 1 120px;">Log In</button>
        <button type="button" id="tabAuthSignup" class="btn btn-sm ${mode === "signup" ? "btn-primary" : "btn-secondary"}" style="flex:1 1 120px;">Create Account</button>
      </div>

      <button type="button" id="modalGoogleBtn" class="btn btn-gold btn-wrap" style="width:100%; margin-bottom:12px;">
        🌐 Continue with Google (Recommended • Live Kitchen Sync)
      </button>
      <div id="googleAuthHelpSlot"></div>

      <hr class="divider" />
      <p style="font-size:0.82rem; color:var(--text-muted); margin:0 0 10px;">
        Or register / log in with Ethiopian Phone Number (+251) &amp; Password:
      </p>

      <form id="phoneAuthForm">
        ${mode === "signup" ? `<div class="field"><label>Full Name</label><input id="authFullName" required placeholder="Abebe Kebede" /></div>` : ""}
        <div class="field"><label>🇪🇹 +251 Phone Number (9 digits)</label><input id="authPhone" required placeholder="911223344" maxlength="13" /></div>
        <div class="field"><label>Password (min 6 characters)</label><input id="authPassword" type="password" required minlength="6" /></div>
        <div id="authErrorMsg" style="color:var(--crimson); font-size:0.84rem; margin-bottom:8px;"></div>
        <button type="submit" class="btn btn-primary" style="width:100%;">${mode === "signup" ? "Create Account & Continue" : "Log In"}</button>
      </form>
    `);

    document.getElementById("tabAuthLogin").onclick = () => { mode = "login"; renderForm(); };
    document.getElementById("tabAuthSignup").onclick = () => { mode = "signup"; renderForm(); };
    document.getElementById("modalGoogleBtn").onclick = async () => {
      await triggerGoogleSignIn(document.getElementById("googleAuthHelpSlot"));
      if (resumeCheckout && isAuthenticatedForOrdering() && state.cart.length) openCartDrawer();
    };

    document.getElementById("phoneAuthForm").onsubmit = async (e) => {
      e.preventDefault();
      const errEl = document.getElementById("authErrorMsg");
      errEl.textContent = "";
      const nine = normalizeNineDigits(document.getElementById("authPhone").value);
      const pass = document.getElementById("authPassword").value;
      if (nine.length !== 9) {
        errEl.textContent = "Enter a valid 9-digit Ethiopian phone number (e.g. 911223344).";
        return;
      }
      const passHash = await sha256Hex(`wudu_${nine}_${pass}`);
      const accounts = loadPhoneAccounts();

      if (mode === "signup") {
        const fullName = document.getElementById("authFullName").value.trim();
        if (!fullName) { errEl.textContent = "Please enter your full name."; return; }
        if (accounts.some((a) => a.nineDigits === nine)) {
          errEl.textContent = "This phone number already has an account. Please Log In.";
          return;
        }
        const rec = { fullName, nineDigits: nine, phoneE164: `+251${nine}`, passHash };
        accounts.push(rec);
        savePhoneAccounts(accounts);
        setActiveLocalAccount(rec);
      } else {
        const match = accounts.find((a) => a.nineDigits === nine && a.passHash === passHash);
        if (!match) {
          errEl.textContent = "Incorrect phone number or password.";
          return;
        }
        setActiveLocalAccount(match);
      }

      state.addresses = loadLocalAddresses();
      state.orders = loadLocalPreviewOrders();
      closeModal();
      renderAll();
      toast(`Welcome, ${state.localAccount.fullName}!`);
      if (resumeCheckout && state.cart.length) openCartDrawer();
    };
  };
  renderForm();
}

// ============================================================
// Admin Portal & Rider Portal
// ============================================================
function renderAdminPortal() {
  const content = document.getElementById("adminPortalContent");
  document.querySelectorAll("#adminSubTabs .pill-tab").forEach((b) => {
    b.classList.toggle("active", b.dataset.adminTab === state.adminTab);
  });

  if (state.adminTab === "overview") {
    const totalSales = state.allOrders.filter((o) => o.status !== "CANCELLED").reduce((s, o) => s + Number(o.totalEtb || 0), 0);
    const pending = state.allOrders.filter((o) => o.status === "PENDING").length;
    const delivered = state.allOrders.filter((o) => o.status === "DELIVERED").length;
    content.innerHTML = `
      <div class="kpi-grid">
        <div class="kpi-card"><span>Total Orders</span><strong>${state.allOrders.length}</strong></div>
        <div class="kpi-card"><span>Pending Orders</span><strong>${pending}</strong></div>
        <div class="kpi-card"><span>Delivered</span><strong>${delivered}</strong></div>
        <div class="kpi-card"><span>Total Sales</span><strong>${fmtEtb(totalSales)}</strong></div>
        <div class="kpi-card"><span>Menu Items</span><strong>${state.products.length}</strong></div>
        <div class="kpi-card"><span>Customers</span><strong>${state.allUsers.length}</strong></div>
      </div>
      <div class="card" style="margin-bottom:14px; display:flex; justify-content:space-between; flex-wrap:wrap; gap:10px; align-items:center;">
        <div style="min-width:0; flex:1 1 220px;">
          <strong>📱 Android App Version Control (<span id="adminApkVersionLabel">v1.5</span>)</strong>
          <div style="font-size:0.84rem; color:var(--text-muted);">Customers, Admins &amp; Riders on older APKs automatically receive an "Update New Version" alert when a newer APK is published.</div>
        </div>
        <a id="adminDownloadApkBtn" class="btn btn-success btn-sm" href="WuduCafe-v1.5.apk" download="WuduCafe-v1.5.apk">⬇ Latest APK (18.5 MB)</a>
      </div>
      <div class="card">
        <h3>Recent Orders</h3>
        <div class="stack-list" style="margin-top:12px;">
          ${state.allOrders.slice(0, 6).map((o) => `
            <div style="display:flex; justify-content:space-between; flex-wrap:wrap; gap:8px; border-bottom:1px solid var(--warm-border); padding-bottom:8px; align-items:center;">
              <div style="min-width:0; flex:1 1 180px;"><strong>${esc(o.orderNumber)}</strong> • ${esc(o.customerName)} (${fmtEtb(o.totalEtb)})</div>
              <span class="status-badge status-${esc(o.status)}">${esc(o.status)}</span>
            </div>
          `).join("") || "<p>No orders yet.</p>"}
        </div>
      </div>
    `;
    return;
  }

  if (state.adminTab === "orders") {
    const ridersList = state.allRiders || [];
    const approvedRiders = ridersList.filter((r) => r.approved === true);
    content.innerHTML = `<div class="stack-list">
      ${state.allOrders.map((o) => `
        <div class="card">
          <div style="display:flex; justify-content:space-between; flex-wrap:wrap; gap:8px; align-items:flex-start;">
            <div style="min-width:0; flex:1 1 220px;">
              <strong>${esc(o.orderNumber)}</strong> • ${esc(o.customerName)} (${esc(o.customerPhone)})
              <div style="font-size:0.84rem; color:var(--text-muted);">${esc(o.deliverySubCity)} — ${esc(o.deliveryStreetDetails)}</div>
              <div style="font-size:0.8rem; margin-top:4px; color:${o.riderName ? "var(--rider-teal)" : "var(--text-muted)"}; font-weight:600;">
                ${o.riderName ? `🚴 Rider: ${esc(o.riderName)} (${esc(o.riderVehicle || "Rider")})` : "⏳ No rider assigned yet"}
              </div>
            </div>
            <span class="status-badge status-${esc(o.status)}">${esc(o.status)}</span>
          </div>
          <div style="display:flex; gap:8px; flex-wrap:wrap; margin-top:12px; align-items:center;">
            <select data-admin-status="${esc(o.id)}" style="padding:8px; border-radius:8px; border:1px solid var(--warm-border); min-width:150px; max-width:100%; flex:1 1 160px;">
              ${["PENDING","CONFIRMED","PREPARING","READY_FOR_PICKUP","OUT_FOR_DELIVERY","DELIVERED","CANCELLED"].map((st) =>
                `<option value="${st}" ${o.status === st ? "selected" : ""}>${st}</option>`
              ).join("")}
            </select>
            <button type="button" class="btn btn-admin btn-sm" data-save-status="${esc(o.id)}">Update Status</button>
          </div>
          <div style="display:flex; gap:8px; flex-wrap:wrap; margin-top:10px; align-items:center; padding-top:10px; border-top:1px dashed var(--warm-border);">
            <select data-admin-rider="${esc(o.id)}" style="padding:8px; border-radius:8px; border:1px solid var(--warm-border); min-width:160px; max-width:100%; flex:1 1 180px;">
              <option value="">-- Choose Rider to Assign --</option>
              ${ridersList.map((r) => `
                <option value="${esc(r.riderId)}" ${o.riderId === r.riderId ? "selected" : ""}>
                  ${esc(r.name)} (${esc(r.dutyStatus || "AVAILABLE")}${r.approved ? "" : " - PAUSED"})
                </option>
              `).join("")}
            </select>
            <button type="button" class="btn btn-rider btn-sm" data-assign-specific="${esc(o.id)}">Assign &amp; Notify Rider</button>
            <button type="button" class="btn btn-secondary btn-sm btn-wrap" data-assign-riders="${esc(o.id)}">Broadcast to All Approved (${approvedRiders.length})</button>
          </div>
        </div>
      `).join("") || `<div class="empty-state">No orders found.</div>`}
    </div>`;

    const buildStatusNotifMsg = (st) => {
      switch (st) {
        case "CONFIRMED": return "Your order is confirmed by Wudu Cafe.";
        case "PREPARING": return "Our kitchen & baristas are preparing your fresh order.";
        case "READY_FOR_PICKUP": return "Your order is packed and ready for a Wudu Rider.";
        case "OUT_FOR_DELIVERY": return "Your order is on the way!";
        case "DELIVERED": return "Your order has been delivered. Enjoy!";
        case "CANCELLED": return "Your order was cancelled by Wudu Cafe.";
        default: return "Order status updated.";
      }
    };

    content.querySelectorAll("[data-save-status]").forEach((btn) => {
      btn.onclick = async () => {
        const id = btn.dataset.saveStatus;
        const order = state.allOrders.find((x) => x.id === id);
        if (!order) return;
        const st = content.querySelector(`[data-admin-status="${id}"]`).value;
        try {
          const batch = writeBatch(db);
          const orderUpdates = { status: st, updatedAt: serverTimestamp() };
          const approvedUids = approvedRiders.map((r) => r.riderId).slice(0, 50);
          if (st === "READY_FOR_PICKUP" && !(order.eligibleRiderUids && order.eligibleRiderUids.length)) {
            orderUpdates.eligibleRiderUids = order.riderId ? [order.riderId] : approvedUids;
          }
          batch.update(doc(db, "orders", id), orderUpdates);

          if (order.customerId) {
            batch.set(doc(collection(db, "users", order.customerId, "notifications")), {
              title: `Order ${order.orderNumber}: ${st}`.slice(0, 80),
              message: buildStatusNotifMsg(st).slice(0, 300),
              orderId: order.id,
              orderStatus: st,
              targetPortal: "CUSTOMER",
              read: false,
              createdAt: serverTimestamp()
            });
          }

          if (st === "READY_FOR_PICKUP") {
            const targetRiderIds = order.riderId ? [order.riderId] : approvedUids;
            targetRiderIds.forEach((rUid) => {
              batch.set(doc(collection(db, "users", rUid, "notifications")), {
                title: `New Pickup Ready: ${order.orderNumber}`.slice(0, 80),
                message: `Order for ${order.customerName} -> ${order.deliverySubCity}, ${order.deliveryStreetDetails}. Open Rider Portal to accept!`.slice(0, 300),
                orderId: order.id,
                orderStatus: "READY_FOR_PICKUP",
                targetPortal: "RIDER",
                read: false,
                createdAt: serverTimestamp()
              });
            });
          } else if (st === "CANCELLED" && order.riderId) {
            batch.set(doc(collection(db, "users", order.riderId, "notifications")), {
              title: `Delivery Cancelled (${order.orderNumber})`.slice(0, 80),
              message: `Order ${order.orderNumber} was cancelled by Wudu Cafe.`.slice(0, 300),
              orderId: order.id,
              orderStatus: "CANCELLED",
              targetPortal: "RIDER",
              read: false,
              createdAt: serverTimestamp()
            });
          }

          await batch.commit();
          toast(`Order updated to ${st}`);
        } catch (err) {
          console.error("Update order status error:", err);
          toast(`Failed to update: ${err.message || err}`);
        }
      };
    });

    content.querySelectorAll("[data-assign-specific]").forEach((btn) => {
      btn.onclick = async () => {
        const id = btn.dataset.assignSpecific;
        const order = state.allOrders.find((x) => x.id === id);
        if (!order) return;
        const selectedRiderId = content.querySelector(`[data-admin-rider="${id}"]`)?.value || "";
        if (!selectedRiderId) {
          toast(ridersList.length
            ? "Please choose a rider from the dropdown first."
            : "No riders found! Add a rider in 'Customers & Riders' tab first.");
          return;
        }
        const rider = ridersList.find((r) => r.riderId === selectedRiderId);
        if (!rider) return;

        try {
          const batch = writeBatch(db);
          if (!rider.approved) {
            batch.update(doc(db, "delivery_personnel", rider.riderId), {
              approved: true,
              updatedAt: serverTimestamp()
            });
          }
          batch.update(doc(db, "orders", id), {
            status: "READY_FOR_PICKUP",
            riderId: rider.riderId,
            riderName: String(rider.name || "Rider").slice(0, 80),
            riderVehicle: String(rider.vehicleType || "MOTORCYCLE").slice(0, 40),
            eligibleRiderUids: [rider.riderId],
            updatedAt: serverTimestamp()
          });

          const itemCount = (order.items || []).reduce((s, i) => s + (i.quantity || 1), 0) || 1;
          batch.set(doc(collection(db, "users", rider.riderId, "notifications")), {
            title: `Assigned Pickup: ${order.orderNumber}`.slice(0, 80),
            message: `Pick up ${itemCount} item(s) for ${order.customerName} -> ${order.deliverySubCity}, ${order.deliveryStreetDetails}. Tap to accept!`.slice(0, 300),
            orderId: order.id,
            orderStatus: "READY_FOR_PICKUP",
            targetPortal: "RIDER",
            read: false,
            createdAt: serverTimestamp()
          });

          if (order.customerId) {
            batch.set(doc(collection(db, "users", order.customerId, "notifications")), {
              title: `Rider Assigned: ${order.orderNumber}`.slice(0, 80),
              message: `${rider.name} is assigned to pick up your order from Wudu Cafe.`.slice(0, 300),
              orderId: order.id,
              orderStatus: "READY_FOR_PICKUP",
              targetPortal: "CUSTOMER",
              read: false,
              createdAt: serverTimestamp()
            });
          }

          await batch.commit();
          toast(`Assigned to ${rider.name} & sent notification!`);
        } catch (err) {
          console.error("Assign rider error:", err);
          toast(`Failed to assign rider: ${err.message || err}`);
        }
      };
    });

    content.querySelectorAll("[data-assign-riders]").forEach((btn) => {
      btn.onclick = async () => {
        const id = btn.dataset.assignRiders;
        const order = state.allOrders.find((x) => x.id === id);
        if (!order) return;
        const uids = approvedRiders.map((r) => r.riderId).slice(0, 50);
        if (!uids.length) {
          toast("No approved riders found! Go to 'Customers & Riders' tab and approve a rider first.");
          return;
        }
        try {
          const batch = writeBatch(db);
          batch.update(doc(db, "orders", id), {
            status: "READY_FOR_PICKUP",
            riderId: "",
            riderName: "",
            riderVehicle: "",
            eligibleRiderUids: uids,
            updatedAt: serverTimestamp()
          });

          const itemCount = (order.items || []).reduce((s, i) => s + (i.quantity || 1), 0) || 1;
          uids.forEach((rUid) => {
            batch.set(doc(collection(db, "users", rUid, "notifications")), {
              title: `New Pickup Ready: ${order.orderNumber}`.slice(0, 80),
              message: `${itemCount} item(s) ready for ${order.deliverySubCity} (${fmtEtb(order.totalEtb)}). Open Rider Portal to accept!`.slice(0, 300),
              orderId: order.id,
              orderStatus: "READY_FOR_PICKUP",
              targetPortal: "RIDER",
              read: false,
              createdAt: serverTimestamp()
            });
          });

          if (order.customerId) {
            batch.set(doc(collection(db, "users", order.customerId, "notifications")), {
              title: `Order ${order.orderNumber}: Ready for Pickup`.slice(0, 80),
              message: "Your order is packed and sent to Wudu Riders for pickup.".slice(0, 300),
              orderId: order.id,
              orderStatus: "READY_FOR_PICKUP",
              targetPortal: "CUSTOMER",
              read: false,
              createdAt: serverTimestamp()
            });
          }

          await batch.commit();
          toast(`Dispatched & notified ${uids.length} approved rider(s)!`);
        } catch (err) {
          console.error("Broadcast dispatch error:", err);
          toast(`Dispatch failed: ${err.message || err}`);
        }
      };
    });
    return;
  }

  if (state.adminTab === "payments") {
    content.innerHTML = `<div class="stack-list">
      ${state.allPayments.map((p) => `
        <div class="card" style="display:flex; justify-content:space-between; flex-wrap:wrap; gap:10px; align-items:center;">
          <div style="min-width:0; flex:1 1 220px;">
            <strong>${esc(p.orderNumber)} • ${esc(p.method)}</strong> (${fmtEtb(p.amountEtb)})
            <div style="font-size:0.84rem; color:var(--text-muted);">Ref: <code>${esc(p.transactionRef)}</code> • Payer: ${esc(p.payerAccount)}</div>
          </div>
          <div style="display:flex; flex-wrap:wrap; gap:8px; align-items:center;">
            <span class="status-badge status-${esc(p.status)}">${esc(p.status)}</span>
            ${p.status === "PENDING_VERIFICATION" ? `
              <button type="button" class="btn btn-success btn-sm" data-verify-pay="${esc(p.id)}" data-pay-ord="${esc(p.orderId)}">Verify</button>
              <button type="button" class="btn btn-danger btn-sm" data-reject-pay="${esc(p.id)}" data-pay-ord="${esc(p.orderId)}">Reject</button>
            ` : ""}
          </div>
        </div>
      `).join("") || `<div class="empty-state">No payments yet.</div>`}
    </div>`;

    content.querySelectorAll("[data-verify-pay]").forEach((b) => {
      b.onclick = async () => {
        const batch = writeBatch(db);
        batch.update(doc(db, "payments", b.dataset.verifyPay), {
          status: "VERIFIED",
          verifiedBy: state.firebaseUser.uid,
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "orders", b.dataset.payOrd), {
          paymentStatus: "VERIFIED",
          status: "CONFIRMED",
          updatedAt: serverTimestamp()
        });
        await batch.commit();
        toast("Payment verified & order confirmed!");
      };
    });
    content.querySelectorAll("[data-reject-pay]").forEach((b) => {
      b.onclick = async () => {
        const batch = writeBatch(db);
        batch.update(doc(db, "payments", b.dataset.rejectPay), {
          status: "REJECTED",
          verifiedBy: state.firebaseUser.uid,
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "orders", b.dataset.payOrd), {
          paymentStatus: "REJECTED",
          updatedAt: serverTimestamp()
        });
        await batch.commit();
        toast("Payment marked rejected");
      };
    });
    return;
  }

  if (state.adminTab === "menu") {
    content.innerHTML = `
      <div style="display:flex; gap:10px; flex-wrap:wrap; margin-bottom:14px;">
        <button type="button" class="btn btn-primary" id="adminAddProductBtn">+ Add Food / Drink</button>
        <button type="button" class="btn btn-gold" id="adminAddPromoBtn">+ Create Promo Code</button>
        <button type="button" class="btn btn-secondary" id="adminSeedStarterBtn">Seed Starter Menu to Cloud</button>
      </div>
      <div class="product-grid">
        ${state.products.map((p) => `
          <div class="card">
            <div class="product-thumb key-${esc(p.imageKey || "coffee")}" style="height:120px; border-radius:12px; margin-bottom:10px;">
              ${productImageMarkup(p)}
            </div>
            <strong>${esc(p.name)}</strong>
            <div style="font-size:0.82rem; color:var(--text-muted);">${esc(p.categoryName)} • ${fmtEtb(p.priceEtb)}</div>
            <div style="margin-top:10px; display:flex; flex-wrap:wrap; gap:8px;">
              <button type="button" class="btn btn-danger btn-sm" data-del-prod="${esc(p.id)}">Delete</button>
            </div>
          </div>
        `).join("")}
      </div>
    `;
    document.getElementById("adminSeedStarterBtn").onclick = seedStarterMenuToFirestore;
    document.getElementById("adminAddProductBtn").onclick = openAdminAddProductModal;
    document.getElementById("adminAddPromoBtn").onclick = openAdminAddPromoModal;
    content.querySelectorAll("[data-del-prod]").forEach((b) => {
      b.onclick = async () => {
        await deleteDoc(doc(db, "products", b.dataset.delProd));
        toast("Product deleted");
      };
    });
    return;
  }

  if (state.adminTab === "people") {
    const riderIds = new Set(state.allRiders.map((r) => r.riderId));
    content.innerHTML = `
      <div class="card" style="margin-bottom:16px;">
        <div class="section-header">
          <h3>Approved Riders (${state.allRiders.length})</h3>
          <button type="button" class="btn btn-rider btn-sm" id="adminAddRiderBtn">+ Add Rider by ID</button>
        </div>
        <div class="stack-list">
          ${state.allRiders.map((r) => `
            <div style="display:flex; justify-content:space-between; flex-wrap:wrap; gap:8px; padding:8px 0; border-bottom:1px solid var(--warm-border); align-items:center;">
              <div style="min-width:0; flex:1 1 220px;"><strong>${esc(r.name)}</strong> (${esc(r.vehicleType)} • ${esc(r.plateNumber || "No plate")})<div style="font-size:0.78rem; color:var(--text-muted);">ID: ${esc(r.riderId)}</div></div>
              <div style="display:flex; flex-wrap:wrap; gap:8px; align-items:center;">
                <span class="status-badge status-${r.approved ? "VERIFIED" : "REJECTED"}">${r.approved ? esc(r.dutyStatus) : "PAUSED"}</span>
                <button type="button" class="btn btn-secondary btn-sm" data-toggle-rider="${esc(r.riderId)}" data-rider-approved="${r.approved ? "1" : "0"}">${r.approved ? "Pause" : "Approve"}</button>
              </div>
            </div>
          `).join("") || "<p>No riders registered yet.</p>"}
        </div>
      </div>

      <div class="card">
        <h3>Registered Customers (${state.allUsers.length})</h3>
        <div class="stack-list" style="margin-top:10px;">
          ${state.allUsers.map((u) => `
            <div style="display:flex; justify-content:space-between; flex-wrap:wrap; gap:8px; padding:8px 0; border-bottom:1px solid var(--warm-border); align-items:center;">
              <div style="min-width:0; flex:1 1 220px;">
                <strong>${esc(u.displayName)}</strong> (${esc(u.email || u.phone)})
                <div style="font-size:0.78rem; color:var(--text-muted);">ID: <code>${esc(u.userId)}</code></div>
              </div>
              ${!riderIds.has(u.userId) ? `
                <button type="button" class="btn btn-rider btn-sm" data-promote-uid="${esc(u.userId)}" data-promote-name="${esc(u.displayName)}" data-promote-phone="${esc(u.phone || "")}">+ Add Rider</button>
              ` : `<span class="status-badge status-VERIFIED">RIDER</span>`}
            </div>
          `).join("")}
        </div>
      </div>
    `;
    document.getElementById("adminAddRiderBtn").onclick = () => openAddRiderModal();
    content.querySelectorAll("[data-toggle-rider]").forEach((b) => {
      b.onclick = async () => {
        const riderId = b.dataset.toggleRider;
        const nextApproved = b.dataset.riderApproved !== "1";
        try {
          const batch = writeBatch(db);
          batch.update(doc(db, "delivery_personnel", riderId), {
            approved: nextApproved,
            updatedAt: serverTimestamp()
          });
          batch.set(doc(collection(db, "users", riderId, "notifications")), {
            title: nextApproved ? "Rider Access Approved" : "Rider Access Paused",
            message: nextApproved
              ? "You can now receive and accept Wudu Cafe delivery pickups."
              : "Your Wudu Cafe rider account was temporarily paused by Admin.",
            orderId: "",
            orderStatus: nextApproved ? "RIDER_APPROVED" : "RIDER_PAUSED",
            targetPortal: "RIDER",
            read: false,
            createdAt: serverTimestamp()
          });
          await batch.commit();
          toast(nextApproved ? "Rider approved & notified!" : "Rider paused");
        } catch (err) {
          toast(`Failed: ${err.message || err}`);
        }
      };
    });
    content.querySelectorAll("[data-promote-uid]").forEach((b) => {
      b.onclick = () => openAddRiderModal(b.dataset.promoteUid, b.dataset.promoteName, b.dataset.promotePhone);
    });
  }
}

async function seedStarterMenuToFirestore() {
  const batch = writeBatch(db);
  STARTER_CATEGORIES.forEach((c) => {
    batch.set(doc(db, "categories", c.id), { ...c, createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
  });
  STARTER_PRODUCTS.forEach((p) => {
    batch.set(doc(db, "products", p.id), { ...p, createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
  });
  STARTER_PROMOTIONS.forEach((pr) => {
    batch.set(doc(db, "promotions", pr.id), { ...pr, createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
  });
  await batch.commit();
  toast("Starter menu seeded to Firebase!");
}

function compressFileToBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        const maxSide = 640;
        const scale = Math.min(1, maxSide / Math.max(img.width, img.height));
        const canvas = document.createElement("canvas");
        canvas.width = Math.round(img.width * scale);
        canvas.height = Math.round(img.height * scale);
        const ctx = canvas.getContext("2d");
        ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
        const dataUrl = canvas.toDataURL("image/jpeg", 0.72);
        const base64 = dataUrl.split(",")[1] || "";
        resolve(base64.slice(0, 440000));
      };
      img.onerror = reject;
      img.src = reader.result;
    };
    reader.onerror = reject;
    reader.readAsDataURL(file);
  });
}

function openAdminAddProductModal() {
  let uploadedBase64 = "";
  openModal("Add Menu Product", `
    <form id="adminProdForm">
      <div class="field"><label>Name</label><input id="apName" required /></div>
      <div class="field"><label>Category</label>
        <select id="apCat">
          ${state.categories.map((c) => `<option value="${esc(c.id)}">${esc(c.name)}</option>`).join("")}
        </select>
      </div>
      <div class="field"><label>Price (ETB)</label><input id="apPrice" type="number" min="1" required /></div>
      <div class="field"><label>Default Photo Theme</label>
        <select id="apImgKey">
          <option value="coffee">Ethiopian Coffee / Drinks</option>
          <option value="breakfast">Ethiopian Breakfast / Chechebsa</option>
          <option value="sandwich">Club Sandwich / Grill / Juice</option>
          <option value="hero">Jebena Buna Hero</option>
        </select>
      </div>
      <div class="field"><label>Upload Custom Food Photo (Optional)</label><input id="apFile" type="file" accept="image/*" /></div>
      <div class="field"><label>Description</label><textarea id="apDesc" rows="2" required></textarea></div>
      <label style="display:flex; gap:8px; align-items:center; margin-bottom:12px; font-size:0.86rem;">
        <input id="apFeatured" type="checkbox" checked /> Feature in Best Sellers
      </label>
      <button type="submit" class="btn btn-primary" style="width:100%;">Save Product</button>
    </form>
  `);
  document.getElementById("apFile").onchange = async (e) => {
    const f = e.target.files?.[0];
    if (f) {
      uploadedBase64 = await compressFileToBase64(f);
      toast("Photo compressed and ready!");
    }
  };
  document.getElementById("adminProdForm").onsubmit = async (e) => {
    e.preventDefault();
    const catId = document.getElementById("apCat").value;
    const catName = state.categories.find((c) => c.id === catId)?.name || "Menu";
    const payload = {
      categoryId: catId,
      categoryName: catName,
      name: document.getElementById("apName").value.trim(),
      description: document.getElementById("apDesc").value.trim(),
      priceEtb: Number(document.getElementById("apPrice").value),
      prepTimeMinutes: 10,
      imageKey: document.getElementById("apImgKey").value,
      active: true,
      featured: document.getElementById("apFeatured").checked,
      ratingAvg: 4.8,
      ratingCount: 1,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    };
    if (uploadedBase64) payload.imageBase64 = uploadedBase64;
    await setDoc(doc(collection(db, "products")), payload);
    closeModal();
    toast("Product published to App & Website!");
  };
}

function openAdminAddPromoModal() {
  openModal("Create Promo Code", `
    <form id="adminPromoForm">
      <div class="field"><label>Promo Code (e.g. WUDU20)</label><input id="prCode" required maxlength="24" /></div>
      <div class="field"><label>Title</label><input id="prTitle" required placeholder="Weekend 20% Off" /></div>
      <div class="field"><label>Description</label><input id="prDesc" required placeholder="Save on orders above 300 ETB" /></div>
      <div class="field"><label>Discount %</label><input id="prPct" type="number" min="1" max="90" required value="15" /></div>
      <div class="field"><label>Minimum Order (ETB)</label><input id="prMin" type="number" min="0" required value="250" /></div>
      <button type="submit" class="btn btn-gold" style="width:100%;">Publish Promo</button>
    </form>
  `);
  document.getElementById("adminPromoForm").onsubmit = async (e) => {
    e.preventDefault();
    await setDoc(doc(collection(db, "promotions")), {
      code: document.getElementById("prCode").value.trim().toUpperCase(),
      title: document.getElementById("prTitle").value.trim(),
      description: document.getElementById("prDesc").value.trim(),
      discountPercent: Number(document.getElementById("prPct").value),
      minOrderEtb: Number(document.getElementById("prMin").value),
      active: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    closeModal();
    toast("Promo code published!");
  };
}

function openAddRiderModal(uid = "", name = "", phone = "") {
  openModal("Add / Approve Rider", `
    <form id="addRiderForm">
      <div class="field"><label>User Account ID</label><input id="arUid" required value="${esc(uid)}" /></div>
      <div class="field"><label>Full Name</label><input id="arName" required value="${esc(name)}" /></div>
      <div class="field"><label>Phone</label><input id="arPhone" required value="${esc(phone)}" placeholder="+2519..." /></div>
      <div class="field"><label>Vehicle</label>
        <select id="arVeh">
          <option value="MOTORCYCLE">Motorcycle</option>
          <option value="BICYCLE">Bicycle</option>
          <option value="ON_FOOT">On Foot</option>
        </select>
      </div>
      <div class="field"><label>Plate Number</label><input id="arPlate" value="AA-WUDU" /></div>
      <button type="submit" class="btn btn-rider" style="width:100%;">Approve Rider</button>
    </form>
  `);
  document.getElementById("addRiderForm").onsubmit = async (e) => {
    e.preventDefault();
    const riderId = document.getElementById("arUid").value.trim();
    try {
      const batch = writeBatch(db);
      batch.set(doc(db, "delivery_personnel", riderId), {
        riderId,
        name: document.getElementById("arName").value.trim().slice(0, 80),
        phone: document.getElementById("arPhone").value.trim().slice(0, 25),
        vehicleType: document.getElementById("arVeh").value,
        plateNumber: document.getElementById("arPlate").value.trim().slice(0, 25),
        dutyStatus: "AVAILABLE",
        activeDeliveriesCount: 0,
        totalCompletedDeliveries: 0,
        approved: true,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      batch.set(doc(collection(db, "users", riderId, "notifications")), {
        title: "Rider Access Approved",
        message: "You are approved as a Wudu Cafe Rider! Switch to Rider Portal to accept pickups.",
        orderId: "",
        orderStatus: "RIDER_APPROVED",
        targetPortal: "RIDER",
        read: false,
        createdAt: serverTimestamp()
      });
      await batch.commit();
      closeModal();
      toast("Rider approved & notified!");
    } catch (err) {
      toast(`Failed to add rider: ${err.message || err}`);
    }
  };
}

function renderRiderPortal() {
  const dutyEl = document.getElementById("riderDutyControls");
  const curDuty = state.riderProfile?.dutyStatus || "AVAILABLE";
  dutyEl.innerHTML = ["AVAILABLE", "ON_DELIVERY", "OFFLINE"].map((st) => `
    <button type="button" class="pill-tab ${curDuty === st ? "active" : ""}" data-duty="${st}">${st}</button>
  `).join("");
  dutyEl.querySelectorAll("[data-duty]").forEach((b) => {
    b.onclick = async () => {
      await updateDoc(doc(db, "delivery_personnel", state.firebaseUser.uid), {
        dutyStatus: b.dataset.duty,
        updatedAt: serverTimestamp()
      });
      toast(`Duty status: ${b.dataset.duty}`);
    };
  });

  const activeAssigned = state.riderAssignedOrders.filter((o) =>
    o.status === "READY_FOR_PICKUP" || o.status === "OUT_FOR_DELIVERY"
  );
  const completedAssigned = state.riderAssignedOrders.filter((o) => o.status === "DELIVERED");
  const openBroadcastPickups = state.riderAvailableOrders.filter(
    (p) => !activeAssigned.some((a) => a.id === p.id)
  );
  const allRiderPickups = [...activeAssigned, ...openBroadcastPickups];

  const content = document.getElementById("riderPortalContent");
  content.innerHTML = `
    <div class="section-block">
      <h3>My Assigned &amp; Waiting Deliveries (${activeAssigned.length})</h3>
      <div class="stack-list">
        ${activeAssigned.map((o) => `
          <div class="card">
            <div style="display:flex; justify-content:space-between; flex-wrap:wrap; gap:8px;">
              <strong>${esc(o.orderNumber)} • ${esc(o.customerName)} (${fmtEtb(o.totalEtb)})</strong>
              <span class="status-badge status-${esc(o.status)}">${esc(o.status)}</span>
            </div>
            <p style="margin:6px 0; font-size:0.86rem;">📞 ${esc(o.customerPhone)} • 📍 ${esc(o.deliverySubCity)} — ${esc(o.deliveryStreetDetails)}</p>
            <div style="display:flex; gap:8px; flex-wrap:wrap;">
              ${o.deliveryLat ? `<a class="btn btn-secondary btn-sm" href="https://www.google.com/maps/dir/?api=1&destination=${o.deliveryLat},${o.deliveryLng}" target="_blank" rel="noopener">Open Maps Navigation ↗</a>` : ""}
              ${o.status === "READY_FOR_PICKUP" ? `<button type="button" class="btn btn-rider btn-sm" data-accept-ord="${esc(o.id)}">✓ Accept &amp; Pick Up</button>` : ""}
              ${o.status === "OUT_FOR_DELIVERY" ? `<button type="button" class="btn btn-success btn-sm" data-deliver-ord="${esc(o.id)}">Mark Delivered</button>` : ""}
            </div>
          </div>
        `).join("") || `<div class="empty-state">No deliveries directly assigned right now.</div>`}
      </div>
    </div>

    <div class="section-block">
      <h3>Open Broadcast Pickups (${openBroadcastPickups.length})</h3>
      <div class="stack-list">
        ${openBroadcastPickups.map((o) => `
          <div class="card">
            <strong>${esc(o.orderNumber)}</strong> • ${esc(o.customerName)} (${fmtEtb(o.totalEtb)})
            <p style="margin:6px 0; font-size:0.86rem;">📍 ${esc(o.deliverySubCity)} — ${esc(o.deliveryStreetDetails)}</p>
            <button type="button" class="btn btn-rider btn-sm" data-accept-ord="${esc(o.id)}">✓ Accept &amp; Pick Up</button>
          </div>
        `).join("") || `<div class="empty-state">No open broadcast pickups right now.</div>`}
      </div>
    </div>

    ${completedAssigned.length ? `
      <div class="section-block">
        <h3>Completed Deliveries (${completedAssigned.length})</h3>
        <div class="stack-list">
          ${completedAssigned.slice(0, 8).map((o) => `
            <div class="card" style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px;">
              <div><strong>${esc(o.orderNumber)}</strong> • ${esc(o.customerName)} (${esc(o.deliverySubCity)})</div>
              <span class="status-badge status-DELIVERED">DELIVERED</span>
            </div>
          `).join("")}
        </div>
      </div>
    ` : ""}
  `;

  content.querySelectorAll("[data-accept-ord]").forEach((b) => {
    b.onclick = async () => {
      const ordId = b.dataset.acceptOrd;
      const order = allRiderPickups.find((x) => x.id === ordId);
      const riderName = String(state.riderProfile?.name || state.userProfile?.displayName || "Rider").slice(0, 80);
      const riderVehicle = String(state.riderProfile?.vehicleType || "MOTORCYCLE").slice(0, 40);
      try {
        const batch = writeBatch(db);
        batch.update(doc(db, "orders", ordId), {
          riderId: state.firebaseUser.uid,
          riderName,
          riderVehicle,
          status: "OUT_FOR_DELIVERY",
          updatedAt: serverTimestamp()
        });
        const nextActive = Math.min(50, (state.riderProfile?.activeDeliveriesCount || 0) + 1);
        batch.update(doc(db, "delivery_personnel", state.firebaseUser.uid), {
          dutyStatus: "ON_DELIVERY",
          activeDeliveriesCount: nextActive,
          updatedAt: serverTimestamp()
        });
        if (order?.customerId) {
          batch.set(doc(collection(db, "users", order.customerId, "notifications")), {
            title: `Rider En Route: ${order.orderNumber}`.slice(0, 80),
            message: `${riderName} picked up your order and is heading to ${order.deliverySubCity}.`.slice(0, 300),
            orderId: ordId,
            orderStatus: "OUT_FOR_DELIVERY",
            targetPortal: "CUSTOMER",
            read: false,
            createdAt: serverTimestamp()
          });
        }
        batch.set(doc(collection(db, "admin_notifications")), {
          title: `Picked Up: ${order?.orderNumber || ordId}`.slice(0, 80),
          message: `${riderName} accepted & picked up ${order?.orderNumber || ordId}.`.slice(0, 300),
          orderId: ordId,
          orderStatus: "OUT_FOR_DELIVERY",
          eventType: "ORDER_PICKED_UP",
          senderId: state.firebaseUser.uid,
          senderRole: "RIDER",
          targetPortal: "ADMIN",
          read: false,
          createdAt: serverTimestamp()
        });
        await batch.commit();
        toast("Order accepted — Out for Delivery!");
      } catch (err) {
        console.error("Rider accept error:", err);
        toast(`Could not accept order: ${err.message || err}`);
      }
    };
  });

  content.querySelectorAll("[data-deliver-ord]").forEach((b) => {
    b.onclick = async () => {
      const ordId = b.dataset.deliverOrd;
      const order = allRiderPickups.find((x) => x.id === ordId);
      const riderName = String(state.riderProfile?.name || state.userProfile?.displayName || "Rider").slice(0, 80);
      try {
        const batch = writeBatch(db);
        batch.update(doc(db, "orders", ordId), {
          status: "DELIVERED",
          updatedAt: serverTimestamp()
        });
        const nextActive = Math.max(0, (state.riderProfile?.activeDeliveriesCount || 1) - 1);
        const nextDone = (state.riderProfile?.totalCompletedDeliveries || 0) + 1;
        batch.update(doc(db, "delivery_personnel", state.firebaseUser.uid), {
          dutyStatus: nextActive === 0 ? "AVAILABLE" : "ON_DELIVERY",
          activeDeliveriesCount: nextActive,
          totalCompletedDeliveries: nextDone,
          updatedAt: serverTimestamp()
        });
        if (order?.customerId) {
          batch.set(doc(collection(db, "users", order.customerId, "notifications")), {
            title: `Delivered: ${order.orderNumber}`.slice(0, 80),
            message: `${riderName} delivered your order. Please tap Confirm Receipt in Orders!`.slice(0, 300),
            orderId: ordId,
            orderStatus: "DELIVERED",
            targetPortal: "CUSTOMER",
            read: false,
            createdAt: serverTimestamp()
          });
        }
        batch.set(doc(collection(db, "admin_notifications")), {
          title: `Delivered: ${order?.orderNumber || ordId}`.slice(0, 80),
          message: `${riderName} marked ${order?.orderNumber || ordId} delivered.`.slice(0, 300),
          orderId: ordId,
          orderStatus: "DELIVERED",
          eventType: "ORDER_DELIVERED",
          senderId: state.firebaseUser.uid,
          senderRole: "RIDER",
          targetPortal: "ADMIN",
          read: false,
          createdAt: serverTimestamp()
        });
        await batch.commit();
        toast("Delivery completed!");
      } catch (err) {
        console.error("Rider deliver error:", err);
        toast(`Failed to mark delivered: ${err.message || err}`);
      }
    };
  });
}

// ============================================================
// Portal Switcher & Notifications Modal
// ============================================================
function openPortalSwitcherModal() {
  openModal("Switch Portal", `
    <div class="stack-list">
      <button type="button" class="btn btn-primary" id="swCustBtn">🍽️ Customer Store</button>
      ${state.isAdmin ? `<button type="button" class="btn btn-admin" id="swAdmBtn">🛡️ Admin Dashboard</button>` : ""}
      ${state.isRider ? `<button type="button" class="btn btn-rider" id="swRidBtn">🚴 Rider Delivery Portal</button>` : ""}
    </div>
  `);
  document.getElementById("swCustBtn").onclick = () => { state.activePortal = "CUSTOMER"; closeModal(); renderAll(); };
  const adm = document.getElementById("swAdmBtn");
  if (adm) adm.onclick = () => { state.activePortal = "ADMIN"; closeModal(); renderAll(); };
  const rid = document.getElementById("swRidBtn");
  if (rid) rid.onclick = () => { state.activePortal = "RIDER"; closeModal(); renderAll(); };
}

function openNotificationsModal() {
  const unreadIds = state.notifications.filter((n) => !n.read).map((n) => n.id);
  openModal("Notifications", `
    ${unreadIds.length ? `<div style="margin-bottom:12px;"><button type="button" class="btn btn-secondary btn-sm" id="markAllNotifsReadBtn">Mark All Read (${unreadIds.length})</button></div>` : ""}
    <div class="stack-list">
      ${state.notifications.length ? state.notifications.map((n) => `
        <div class="card" style="padding:12px; border-left:4px solid ${n.targetPortal === "RIDER" ? "var(--rider-teal)" : "var(--terracotta)"}; opacity:${n.read ? "0.78" : "1"};">
          <div style="display:flex; justify-content:space-between; flex-wrap:wrap; gap:8px; align-items:center;">
            <strong style="min-width:0; flex:1 1 180px;">${esc(n.title)}</strong>
            ${!n.read ? `<span class="status-badge status-READY_FOR_PICKUP">NEW</span>` : ""}
          </div>
          <p style="margin:4px 0 8px; font-size:0.86rem; color:var(--text-muted);">${esc(n.message)}</p>
          ${n.targetPortal === "RIDER" && state.isRider ? `
            <button type="button" class="btn btn-rider btn-sm btn-wrap" data-open-rider-notif="${esc(n.id)}">🚴 Open Rider Portal &amp; Accept</button>
          ` : ""}
        </div>
      `).join("") : `<div class="empty-state">No notifications yet.</div>`}
    </div>
  `);
  const markBtn = document.getElementById("markAllNotifsReadBtn");
  if (markBtn) {
    markBtn.onclick = async () => {
      try {
        const batch = writeBatch(db);
        unreadIds.slice(0, 100).forEach((id) => {
          batch.update(doc(db, "users", state.firebaseUser.uid, "notifications", id), { read: true });
        });
        await batch.commit();
        closeModal();
      } catch (err) {
        toast(`Could not mark read: ${err.message || err}`);
      }
    };
  }
  document.querySelectorAll("[data-open-rider-notif]").forEach((b) => {
    b.onclick = async () => {
      try {
        await updateDoc(doc(db, "users", state.firebaseUser.uid, "notifications", b.dataset.openRiderNotif), { read: true });
      } catch { /* ignore */ }
      state.activePortal = "RIDER";
      closeModal();
      renderAll();
    };
  });
}

function openModal(title, html) {
  document.getElementById("modalTitle").textContent = title;
  document.getElementById("modalBody").innerHTML = html;
  document.getElementById("modalBackdrop").classList.remove("hidden");
}

function closeModal() {
  document.getElementById("modalBackdrop").classList.add("hidden");
}

// ============================================================
// Wire Global DOM Listeners
// ============================================================
document.getElementById("brandHomeBtn").onclick = () => {
  state.activePortal = "CUSTOMER";
  state.customerView = "menu";
  renderAll();
};

document.querySelectorAll("#customerSubNav .subnav-tab").forEach((tab) => {
  tab.onclick = () => {
    state.activePortal = "CUSTOMER";
    state.customerView = tab.dataset.view;
    renderAll();
  };
});

document.querySelectorAll("#adminSubTabs .pill-tab").forEach((tab) => {
  tab.onclick = () => {
    state.adminTab = tab.dataset.adminTab;
    renderAdminPortal();
  };
});

const searchInput = document.getElementById("searchInput");
const clearSearchBtn = document.getElementById("clearSearchBtn");
searchInput.addEventListener("input", () => {
  state.searchQuery = searchInput.value;
  clearSearchBtn.classList.toggle("hidden", !searchInput.value);
  state.customerView = "menu";
  state.activePortal = "CUSTOMER";
  renderAll();
});
clearSearchBtn.onclick = () => {
  searchInput.value = "";
  state.searchQuery = "";
  clearSearchBtn.classList.add("hidden");
  renderMenuView();
};
document.getElementById("searchSubmitBtn").onclick = () => {
  state.searchQuery = searchInput.value;
  state.customerView = "menu";
  state.activePortal = "CUSTOMER";
  renderAll();
};

document.querySelectorAll("#quickSearchChips .chip-link").forEach((chip) => {
  chip.onclick = () => {
    const q = chip.dataset.query;
    searchInput.value = searchInput.value.toLowerCase() === q.toLowerCase() ? "" : q;
    state.searchQuery = searchInput.value;
    clearSearchBtn.classList.toggle("hidden", !searchInput.value);
    state.customerView = "menu";
    state.activePortal = "CUSTOMER";
    renderAll();
  };
});

document.getElementById("accountBtn").onclick = () => {
  if (isAuthenticatedForOrdering()) {
    state.activePortal = "CUSTOMER";
    state.customerView = "account";
    renderAll();
  } else {
    openAuthModal("login", false);
  }
};

document.getElementById("heroAuthCta").onclick = () => openAuthModal("signup", false);
document.getElementById("portalSwitcherBtn").onclick = openPortalSwitcherModal;
document.getElementById("notifBtn").onclick = openNotificationsModal;
document.getElementById("cartBtn").onclick = openCartDrawer;
document.getElementById("floatingBagBar").onclick = openCartDrawer;
document.getElementById("closeCartBtn").onclick = closeCartDrawer;
document.getElementById("cartDrawerBackdrop").onclick = closeCartDrawer;
document.getElementById("closeModalBtn").onclick = closeModal;
document.getElementById("modalBackdrop").onclick = (e) => {
  if (e.target.id === "modalBackdrop") closeModal();
};
document.getElementById("ordersToMenuBtn").onclick = () => {
  state.customerView = "menu";
  renderAll();
};

// Smart Android App Download Banner
const appDownloadBanner = document.getElementById("appDownloadBanner");
const closeAppBannerBtn = document.getElementById("closeAppBannerBtn");
const downloadApkBannerBtn = document.getElementById("downloadApkBannerBtn");
const footerApkBtn = document.getElementById("footerApkBtn");

if (appDownloadBanner && sessionStorage.getItem("wudu_hide_apk_banner") === "1") {
  appDownloadBanner.classList.add("hidden");
}
if (closeAppBannerBtn && appDownloadBanner) {
  closeAppBannerBtn.onclick = () => {
    appDownloadBanner.classList.add("hidden");
    sessionStorage.setItem("wudu_hide_apk_banner", "1");
  };
}
const notifyApkDownload = () => {
  toast("Downloading compact Wudu Cafe APK (18.5 MB)... If slow on your network, try 'Fast Mirror' in the footer.");
};
if (downloadApkBannerBtn) downloadApkBannerBtn.onclick = notifyApkDownload;
if (footerApkBtn) footerApkBtn.onclick = notifyApkDownload;

// Point downloads to the fastest verified CDN endpoint (Cloudflare/jsDelivr when cached, else clean GitHub Pages file)
(async function syncLatestApkMetadata() {
  try {
    const res = await fetch(`version.json?t=${Date.now()}`, { cache: "no-store" });
    if (!res.ok) return;
    const data = await res.json();
    const vName = String(data.latestVersionName || "1.5");
    const sizeLabel = String(data.sizeLabel || "18.5 MB");
    const apkFile = String(data.apkFile || `WuduCafe-v${vName}.apk`);
    const directHref = String(data.directUrl || apkFile);
    const cdnHref = String(data.apkUrl || "");
    const releaseHref = String(data.releaseUrl || "");

    const applyHref = (href) => {
      if (downloadApkBannerBtn) {
        downloadApkBannerBtn.href = href;
        downloadApkBannerBtn.setAttribute("download", apkFile);
      }
      if (footerApkBtn) {
        footerApkBtn.href = href;
        footerApkBtn.setAttribute("download", apkFile);
        footerApkBtn.textContent = `⬇ Android APK (v${vName} • ${sizeLabel})`;
      }
      const adminApkBtn = document.getElementById("adminDownloadApkBtn");
      if (adminApkBtn) {
        adminApkBtn.href = href;
        adminApkBtn.setAttribute("download", apkFile);
        adminApkBtn.textContent = `⬇ Latest APK (${sizeLabel})`;
      }
    };

    applyHref(directHref);
    const titleEl = document.getElementById("apkBannerTitle");
    if (titleEl) titleEl.textContent = `Download Wudu Cafe App (APK v${vName} • ${sizeLabel})`;
    if (downloadApkBannerBtn) downloadApkBannerBtn.textContent = `⬇ Download (${sizeLabel})`;
    const adminVerLabel = document.getElementById("adminApkVersionLabel");
    if (adminVerLabel) adminVerLabel.textContent = `v${vName}`;
    const mirrorBtn = document.getElementById("footerMirrorApkBtn");
    if (mirrorBtn && releaseHref) mirrorBtn.href = releaseHref;

    // Upgrade automatically to multi-CDN (Cloudflare + Fastly) if reachable and ready
    if (cdnHref.startsWith("https://cdn.jsdelivr.net/")) {
      const ctrl = typeof AbortController !== "undefined" ? new AbortController() : null;
      const timer = ctrl ? setTimeout(() => ctrl.abort(), 3000) : null;
      try {
        const headRes = await fetch(cdnHref, {
          method: "HEAD",
          signal: ctrl ? ctrl.signal : undefined
        });
        if (headRes.ok) {
          applyHref(cdnHref);
        }
      } catch { /* Keep directHref fallback */ }
      if (timer) clearTimeout(timer);
    }
  } catch { /* ignore offline check */ }
})();

// Initial Paint
renderAll();
