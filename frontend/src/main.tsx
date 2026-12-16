import { createRoot } from "react-dom/client";
import { MantineProvider, createTheme } from "@mantine/core";
import "@mantine/core/styles.css";
import "@fontsource-variable/manrope";
import "./style.css";
import { App } from "./App";

const theme = createTheme({
  fontFamily: "Manrope Variable, sans-serif",
  primaryShade: 6,
  defaultRadius: "md",
});

createRoot(document.getElementById("root")!).render(
  <MantineProvider theme={theme} defaultColorScheme="dark">
    <App />
  </MantineProvider>,
);
