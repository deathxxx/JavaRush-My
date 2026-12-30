// "use client";

// import { useState, type CSSProperties } from "react";

// type TextVariant = "Hello, ChatGPT!" | "Hello, Next 16!";

// const HELLO_CHATGPT: TextVariant = "Hello, ChatGPT!";
// const HELLO_NEXT: TextVariant = "Hello, Next 16!";

// const styles: Record<string, CSSProperties> = {
//   main: {
//     minHeight: "100vh",
//     display: "flex",
//     alignItems: "center",
//     justifyContent: "center",
//     padding: 24,
//   },
//   card: {
//     width: "100%",
//     maxWidth: 560,
//     border: "1px solid #e2e8f0",
//     background: "#ffffff",
//     borderRadius: 16,
//     padding: 24,
//     boxShadow: "0 1px 2px rgba(0,0,0,0.06)",
//   },
//   title: {
//     margin: 0,
//     fontSize: 32,
//     lineHeight: 1.2,
//     letterSpacing: "-0.02em",
//   },
//   button: {
//     marginTop: 16,
//     padding: "10px 14px",
//     borderRadius: 12,
//     border: "1px solid #0284c7",
//     background: "#0284c7",
//     color: "#ffffff",
//     fontWeight: 600,
//     cursor: "pointer",
//   },
//   current: {
//     marginTop: 16,
//     fontSize: 14,
//     color: "#334155",
//   },
// };

// export default function HomePage() {
//   const [text, setText] = useState<TextVariant>(HELLO_CHATGPT);

//   function onChangeTextClick() {
//     // TODO: Реализуйте переключение значения `text` между HELLO_CHATGPT и HELLO_NEXT при каждом клике по кнопке.
//     // TODO: Переключение должно работать в обе стороны (туда-обратно) и оставаться детерминированным, без API и асинхронности.
//     setText(HELLO_NEXT);
//   }

//   return (
//     <main style={styles.main}>
//       <div style={styles.card}>
//         <h1 style={styles.title}>
//           {/* TODO: Используйте значение из состояния `text` как заголовок (должно обновляться синхронно при клике) */}
//           {HELLO_CHATGPT}
//         </h1>

//         <button type="button" onClick={onChangeTextClick} style={styles.button}>
//           Change text
//         </button>

//         <p style={styles.current}>
//           Current text:{" "}
//           <b>
//             {/* TODO: Отобразите здесь текущее значение текста из состояния `text` */}
//             {"—"}
//           </b>
//         </p>

//         {/* `text` сейчас намеренно не используется в UI — это часть задания */}
//         {text ? null : null}
//       </div>
//     </main>
//   );
// }


// #_____________________________
"use client";

import { useState, type CSSProperties } from "react";

type TextVariant = "Hello, ChatGPT!" | "Hello, Next 16!";

const HELLO_CHATGPT: TextVariant = "Hello, ChatGPT!";
const HELLO_NEXT: TextVariant = "Hello, Next 16!";

const styles: Record<string, CSSProperties> = {
  main: {
    minHeight: "100vh",
    display: "flex",
    alignItems: "center",
    justifyContent: "center",
    padding: 24,
  },
  card: {
    width: "100%",
    maxWidth: 560,
    border: "1px solid #e2e8f0",
    background: "#ffffff",
    borderRadius: 16,
    padding: 24,
    boxShadow: "0 1px 2px rgba(0,0,0,0.06)",
  },
  title: {
    margin: 0,
    fontSize: 32,
    lineHeight: 1.2,
    letterSpacing: "-0.02em",
  },
  button: {
    marginTop: 16,
    padding: "10px 14px",
    borderRadius: 12,
    border: "1px solid #0284c7",
    background: "#0284c7",
    color: "#ffffff",
    fontWeight: 600,
    cursor: "pointer",
  },
  current: {
    marginTop: 16,
    fontSize: 14,
    color: "#334155",
  },
};

export default function HomePage() {
  const [text, setText] = useState<TextVariant>(HELLO_CHATGPT);

  function onToggleText() {
    setText((prev) => (prev === HELLO_CHATGPT ? HELLO_NEXT : HELLO_CHATGPT));
  }

  return (
    <main style={styles.main}>
      <div style={styles.card}>
        {/* Храним и показываем текущее значение в useState */}
        <h1 style={styles.title}>{text}</h1>

        <button type="button" onClick={onToggleText} style={styles.button}>
          Change text
        </button>

        {/* Дублируем значение в тексте ниже, чтобы было явно видно "текущее значение" */}
        <p style={styles.current}>
          Current text: <b>{text}</b>
        </p>
      </div>
    </main>
  );
}
