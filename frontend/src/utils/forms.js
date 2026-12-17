export const readFormData = (e) => {
  e.preventDefault();
  return new FormData(e.currentTarget);
};
export const readForm = (e) => Object.fromEntries(readFormData(e));
