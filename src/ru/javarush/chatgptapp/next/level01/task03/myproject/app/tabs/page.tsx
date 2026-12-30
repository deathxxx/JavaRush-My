// "use client";

// import { useState } from "react";

// type ActiveTab = "about" | "docs" | "pricing";

// const TABS: Array<{ key: ActiveTab; label: "About" | "Docs" | "Pricing" }> = [
//   { key: "about", label: "About" },
//   { key: "docs", label: "Docs" },
//   { key: "pricing", label: "Pricing" },
// ];

// export default function TabsPage() {
//   // Важно: строго типизированное состояние union, без any.
//   const [activeTab, setActiveTab] = useState<ActiveTab>("about");

//   // TODO: Используйте activeTab, чтобы выбирать правильный контент для вкладки.
//   // Критерий готовности: при смене activeTab под кнопками показывается соответствующий текст.
//   const content = getTabContent("about");

//   function handleTabClick(nextTab: ActiveTab) {
//     // TODO: Реализуйте переключение активной вкладки по клику.
//     // Критерий готовности: при клике по “Docs” и “Pricing” меняется activeTab и обновляется контент.
//     // Сейчас заглушка намеренно не меняет состояние.
//     setActiveTab((prev) => prev);
//   }

//   return (
//     <main className="min-h-screen flex items-start justify-center p-6">
//       <div className="w-full max-w-2xl rounded-2xl border border-slate-200 dark:border-slate-800 bg-white/70 dark:bg-slate-950/40 shadow-sm p-6">
//         <h1 className="text-2xl font-semibold tracking-tight">Tabs</h1>
//         <p className="mt-2 text-sm text-slate-600 dark:text-slate-300">
//           Шаблон: реализуйте переключение вкладок локально (без API и внешних библиотек).
//         </p>

//         <div className="mt-5 flex gap-2 flex-wrap" role="tablist" aria-label="Simple tabs switcher">
//           {TABS.map((t) => {
//             // TODO: Вычислите, является ли вкладка активной, используя activeTab.
//             // Критерий готовности: isActive === true только у одной вкладки.
//             const isActive = false;

//             const base =
//               "cursor-pointer rounded-xl px-4 py-2 text-sm font-semibold border transition";

//             // TODO: Добавьте явную индикацию активной вкладки:
//             // - aria-selected должен соответствовать isActive
//             // - визуальный стиль должен отличаться для активной/неактивной
//             const className = [
//               base,
//               "bg-white/60 dark:bg-slate-950/30 text-slate-800 dark:text-slate-100 border-slate-200 dark:border-slate-800 hover:bg-white dark:hover:bg-slate-950/50",
//             ].join(" ");

//             return (
//               <button
//                 key={t.key}
//                 type="button"
//                 role="tab"
//                 aria-selected={isActive}
//                 className={className}
//                 onClick={() => handleTabClick(t.key)}
//               >
//                 {t.label}
//               </button>
//             );
//           })}
//         </div>

//         <section
//           className="mt-5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-900/30 p-4"
//           role="tabpanel"
//         >
//           <h2 className="text-sm font-semibold">{content.title}</h2>
//           <p className="mt-2 text-sm text-slate-700 dark:text-slate-200">{content.body}</p>
//         </section>

//         <div className="mt-4 text-xs text-slate-500 dark:text-slate-400">
//           activeTab: <code className="font-mono">{activeTab}</code>
//         </div>
//       </div>
//     </main>
//   );
// }

// function getTabContent(tab: ActiveTab): { title: string; body: string } {
//   // TODO: Верните отдельные текстовые блоки для каждой вкладки: "about" | "docs" | "pricing".
//   // Критерий готовности:
//   // - под кнопками отображается ровно один блок
//   // - текст/заголовок соответствуют активной вкладке
//   // - логика детерминированная, без API и внешних библиотек
//   return {
//     title: "Content placeholder",
//     body: `Контент вкладок пока не реализован. Активная вкладка (аргумент): "${tab}".`,
//   };
// }


// #_____________________________
"use client";

import { useState } from "react";

type ActiveTab = "about" | "docs" | "pricing";

const TABS: Array<{ key: ActiveTab; label: "About" | "Docs" | "Pricing" }> = [
  { key: "about", label: "About" },
  { key: "docs", label: "Docs" },
  { key: "pricing", label: "Pricing" },
];

export default function TabsPage() {
  // Важно: строго типизированное состояние union, без any.
  const [activeTab, setActiveTab] = useState<ActiveTab>("about");

  const content = getTabContent(activeTab);

  return (
    <main className="min-h-screen flex items-start justify-center p-6">
      <div className="w-full max-w-2xl rounded-2xl border border-slate-200 dark:border-slate-800 bg-white/70 dark:bg-slate-950/40 shadow-sm p-6">
        <h1 className="text-2xl font-semibold tracking-tight">Tabs</h1>
        <p className="mt-2 text-sm text-slate-600 dark:text-slate-300">
          Простое локальное переключение вкладок (без API, без внешних библиотек).
        </p>

        <div className="mt-5 flex gap-2 flex-wrap" role="tablist" aria-label="Simple tabs switcher">
          {TABS.map((t) => {
            const isActive = t.key === activeTab;

            return (
              <button
                key={t.key}
                type="button"
                role="tab"
                aria-selected={isActive}
                // Явная индикация активной вкладки: и через aria-атрибут, и через визуальный стиль.
                className={[
                  "cursor-pointer rounded-xl px-4 py-2 text-sm font-semibold border transition",
                  isActive
                    ? "bg-slate-900 text-white border-slate-900 dark:bg-white dark:text-slate-900 dark:border-white"
                    : "bg-white/60 dark:bg-slate-950/30 text-slate-800 dark:text-slate-100 border-slate-200 dark:border-slate-800 hover:bg-white dark:hover:bg-slate-950/50",
                ].join(" ")}
                onClick={() => setActiveTab(t.key)}
              >
                {t.label}
                {isActive && <span className="ml-2 text-xs opacity-90">●</span>}
              </button>
            );
          })}
        </div>

        {/* Важно: рендерим ровно один блок контента — два остальных не рендерятся вовсе. */}
        <section
          className="mt-5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-900/30 p-4"
          role="tabpanel"
        >
          <h2 className="text-sm font-semibold">{content.title}</h2>
          <p className="mt-2 text-sm text-slate-700 dark:text-slate-200">{content.body}</p>
        </section>

        <div className="mt-4 text-xs text-slate-500 dark:text-slate-400">
          activeTab: <code className="font-mono">{activeTab}</code>
        </div>
      </div>
    </main>
  );
}

function getTabContent(tab: ActiveTab): { title: string; body: string } {
  // Отдельные текстовые блоки для каждой вкладки (детерминированно, без побочных эффектов).
  switch (tab) {
    case "about":
      return {
        title: "About",
        body: "This is the About tab. It usually contains a short description of the product or project.",
      };
    case "docs":
      return {
        title: "Docs",
        body: "This is the Docs tab. Here you would typically link to documentation or explain how to use the app.",
      };
    case "pricing":
      return {
        title: "Pricing",
        body: "This is the Pricing tab. In a real product, this is where pricing plans and billing rules would live.",
      };
  }
}
