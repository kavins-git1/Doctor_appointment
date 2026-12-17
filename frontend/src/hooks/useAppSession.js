import { useState, useEffect, useRef } from "react";
import { api } from "../api/client.js";
import { go, page } from "../utils/navigation.js";

export function useAppSession() {
  const [route, setRoute] = useState(page),
    [me, setMe] = useState(null),
    [catalog, setCatalog] = useState({ doctors: [], specialties: [] }),
    [note, setNote] = useState(""),
    [busy, setBusy] = useState(false),
    [menu, setMenu] = useState(false);
  const [view, arg, old] = route.split("/");
  function toast(s) {
    setNote(s);
    clearTimeout(timer.current);
    timer.current = setTimeout(() => setNote(""), 5000);
  }
  function clear() {
    delete sessionStorage.token;
    delete sessionStorage.next;
    setMe(null);
    go("login");
  }
  function error(e) {
    if (
      e.response?.status === 401 ||
      e.response?.data?.message?.includes("Session expired")
    )
      clear();
    toast(
      e.response?.data?.message ||
        "Request failed. Check your connection or file size.",
    );
  }
  async function refresh() {
    const token = sessionStorage.token;
    const [c, u] = await Promise.all([
      api.get("/public/catalog"),
      token ? api.get("/me") : null,
    ]);
    if (token === sessionStorage.token) {
      setCatalog(c.data);
      setMe(u?.data || null);
    }
  }
  async function run(fn) {
    if (busy) return;
    setBusy(true);
    try {
      await fn();
    } catch (e) {
      error(e);
    } finally {
      setBusy(false);
    }
  }
  async function post(url, data = {}, dest, msg = "Changes saved") {
    await api.post(url, data);
    await refresh();
    if (dest) go(dest);
    toast(msg);
  }
  useEffect(() => {
    const change = () => {
      setRoute(page());
      setMenu(false);
      window.scrollTo(0, 0);
    };
    window.addEventListener("hashchange", change);
    refresh().catch(error);
    const id = setInterval(() => {
      if (!document.hidden && sessionStorage.token) refresh().catch(error);
    }, 30000);
    return () => {
      clearInterval(id);
      clearTimeout(timer.current);
      window.removeEventListener("hashchange", change);
    };
  }, []);
  function logout() {
    return run(async () => {
      try {
        await api.post("/logout");
      } finally {
        clear();
      }
    });
  }
  const timer = useRef(null);
  return {
    route,
    menu,
    setMenu,
    logout,
    busy,
    note,
    me,
    catalog,
    run,
    post,
    error,
    toast,
    refresh,
    view,
    arg,
    old,
  };
}
