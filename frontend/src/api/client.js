import axios from "axios";
export const api = axios.create({ baseURL: "/api" });
api.interceptors.request.use((c) => {
  if (sessionStorage.token && !c.url.startsWith("/public/"))
    c.headers.Authorization = "Bearer " + sessionStorage.token;
  return c;
});
