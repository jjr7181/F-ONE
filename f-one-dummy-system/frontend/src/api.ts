import axios from "axios";
export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8090",
  withCredentials: true,
});
export const dataOf = <T>(response: { data: { data: T } }) =>
  response.data.data;
