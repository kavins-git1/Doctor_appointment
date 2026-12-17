import React from "react";

export default function Field({
  name,
  label = name,
  type = "text",
  value,
  ...props
}) {
  return (
    <label>
      {label}
      <input
        name={name}
        type={type}
        defaultValue={value ?? ""}
        required
        {...props}
      />
    </label>
  );
}
