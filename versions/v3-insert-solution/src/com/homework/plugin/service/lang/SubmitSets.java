package com.homework.plugin.service.lang;

public final class SubmitSets {
   private static final String SESSION_LOG_FILES = "**/{session}/**";
   private static final SubmitSet.Rule SESSION_LOG_ANY_SIZE = SubmitSet.Rule.of("**/{session}/**");
   private static final SubmitSet.Rule CLAUDE_LOCAL_SETTINGS = SubmitSet.Rule.of("**/.claude/settings.local.json");
   private static final SubmitSet.Rule TASK_CONTEXT = SubmitSet.Rule.of("**/{session}/task/**");
   static final String[] LOCK_FILES = new String[]{"package-lock.json", "npm-shrinkwrap.json", "pnpm-lock.yaml", "*.lock"};
   static final long PYTHON_2026_MAX_OTHER_FILE_BYTES = 102400L;
   static final long JAVA_2026_MAX_OTHER_FILE_BYTES = 102400L;
   static final long SHELL_2026_MAX_OTHER_FILE_BYTES = 102400L;
   static final long QA_2026_MAX_OTHER_FILE_BYTES = 102400L;
   static final long NEW_2026_MAX_OTHER_FILE_BYTES = 102400L;
   public static final SubmitSet DEFAULT = SubmitSet.builder("DEFAULT")
      .closedAnywhere("target", "build", "out", "bin", "node_modules", ".gradle", ".git", ".idea")
      .walkOpensClosed()
      .refuse(SubmitSet.Rule.of("gradle-wrapper.jar", "gradle-wrapper.properties", "package-lock.json", ".ds_store", "thumbs.db"), TASK_CONTEXT)
      .build();
   public static final SubmitSet PYTHON_2026 = SubmitSet.builder("PYTHON_2026")
      .closedAnywhere(
         ".venv",
         "venv",
         "env",
         "site-packages",
         "__pycache__",
         ".pytest_cache",
         ".mypy_cache",
         ".ruff_cache",
         ".ipynb_checkpoints",
         ".tox",
         ".nox",
         ".git",
         ".idea",
         "node_modules",
         "*.egg-info"
      )
      .refuse(
         SubmitSet.Rule.of("*.pyc", "*.pyo"),
         CLAUDE_LOCAL_SETTINGS,
         TASK_CONTEXT,
         SubmitSet.Rule.of("gradle-wrapper.jar", "gradle-wrapper.properties", "package-lock.json", ".ds_store", "thumbs.db", ".env")
      )
      .sizeLimit(102400L, SubmitSet.Rule.of("*.py"), SESSION_LOG_ANY_SIZE)
      .build();
   public static final SubmitSet JAVA_2026 = SubmitSet.builder("JAVA_2026")
      .closedAnywhere("target", "build", "out", "bin", "node_modules", ".gradle", ".git", ".idea", ".kotlin")
      .refuse(
         SubmitSet.Rule.of("*.class"),
         CLAUDE_LOCAL_SETTINGS,
         TASK_CONTEXT,
         SubmitSet.Rule.of("gradle-wrapper.jar", "package-lock.json", ".ds_store", "thumbs.db", ".env")
      )
      .sizeLimit(102400L, SubmitSet.Rule.of("*.java", "*.kt", "*.kts", "*.gradle"), SESSION_LOG_ANY_SIZE)
      .build();
   public static final SubmitSet SHELL_2026 = SubmitSet.builder("SHELL_2026")
      .closedAnywhere("target", "build", "out", "bin", "node_modules", ".gradle", ".git", ".idea", ".venv", "__pycache__", "*.git")
      .refuse(CLAUDE_LOCAL_SETTINGS, TASK_CONTEXT, SubmitSet.Rule.of("gradle-wrapper.jar", "gradle-wrapper.properties", ".ds_store", "thumbs.db"))
      .sizeLimit(
         102400L,
         SESSION_LOG_ANY_SIZE,
         SubmitSet.Rule.of("*.sh", "*.yaml", "*.yml", "*.md", "*.json", "answer.txt", "submission.txt", "dockerfile", "dockerfile.*", "*.dockerfile")
            .except(LOCK_FILES)
      )
      .readsFromDisk()
      .order(
         SubmitSet.Stage.of("solution.sh", SubmitSet.Rule.of("solution.sh")),
         SubmitSet.Stage.of("answer.txt", SubmitSet.Rule.of("answer.txt")),
         SubmitSet.Stage.of("submission.txt", SubmitSet.Rule.of("submission.txt")),
         SubmitSet.Stage.rest(),
         SubmitSet.Stage.sessionLog(),
         SubmitSet.Stage.of("init.sh", SubmitSet.Rule.of("/init.sh")),
         SubmitSet.Stage.of("clean.sh", SubmitSet.Rule.of("/clean.sh")),
         SubmitSet.Stage.of("lock", SubmitSet.Rule.of(LOCK_FILES))
      )
      .build();
   static final SubmitSet.Rule QA_ANSWER_JSON = SubmitSet.Rule.of(
      "/collection.json", "/environment.json", "/postman/*.postman_collection.json", "/postman/*.postman_environment.json"
   );
   public static final SubmitSet QA_2026 = SubmitSet.builder("QA_2026")
      .closedAnywhere(
         "node_modules",
         "test-results",
         "playwright-report",
         "blob-report",
         ".playwright-mcp",
         "newman",
         ".git",
         ".idea",
         ".vscode",
         ".venv",
         "venv",
         "__pycache__",
         "target",
         "build",
         "out",
         "bin",
         ".gradle"
      )
      .closedFromRoot("/shop", SubmitSet.Signature.POLKA_SHOP)
      .refuse(
         CLAUDE_LOCAL_SETTINGS,
         TASK_CONTEXT,
         SubmitSet.Rule.of("package-lock.json", ".ds_store", "thumbs.db"),
         SubmitSet.Rule.of(
            "*.xlsx", "*.docx", "*.pdf", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp", "*.webm", "*.mp4", "*.mov", "*.avi", "*.mkv", "*.zip", "*.bin", "*.exe"
         ),
         SubmitSet.Rule.of("**/{session}/**").except("**/{session}/**/cc-transcript.txt")
      )
      .sizeLimit(102400L, SESSION_LOG_ANY_SIZE, SubmitSet.Rule.of("*.ts"), QA_ANSWER_JSON, SubmitSet.Rule.of("/*.md", "/*.txt"))
      .readsFromDisk()
      .order(
         SubmitSet.Stage.of("answer", SubmitSet.Rule.of("/answer.txt")),
         SubmitSet.Stage.of("root-text", SubmitSet.Rule.of("/*.md", "/*.txt").except("/readme.md", "/rules.md", "/requirements*.md")),
         SubmitSet.Stage.of("collections", QA_ANSWER_JSON),
         SubmitSet.Stage.of(
            "code",
            SubmitSet.Rule.of(
               "/playwright.config.ts",
               "/.mcp.json",
               "/.gitignore",
               "/.env",
               "/tests/**/*.ts",
               "/pages/**/*.ts",
               "/specs/**/*.md",
               "/.claude/agents/*.md",
               "/.github/workflows/*.yml",
               "/.github/workflows/*.yaml"
            )
         ),
         SubmitSet.Stage.of("orders-and-runs", SubmitSet.Rule.of("/orders/**", "/runs/**")),
         SubmitSet.Stage.sessionLog(),
         SubmitSet.Stage.rest()
      )
      .build();
   public static final SubmitSet TYPESCRIPT_2026 = SubmitSet.builder("TYPESCRIPT_2026")
      .closedAnywhere(
         "node_modules",
         ".git",
         ".idea",
         ".vscode",
         "out",
         "dist",
         "dist-ssr",
         "uploads",
         ".playwright-mcp",
         ".venv",
         "venv",
         "__pycache__",
         "coverage",
         ".nyc_output",
         "test-results",
         "playwright-report",
         "blob-report",
         "target",
         "build",
         "bin",
         ".gradle",
         "course-server"
      )
      .closedFromRoot("/.claude/worktrees")
      .closedFromRoot("/course")
      .refuse(
         SubmitSet.Rule.of(".env", ".env.*").except(".env.example"),
         SubmitSet.Rule.of(
            "*.db",
            "*.db-wal",
            "*.db-shm",
            "*.db-journal",
            "*.sqlite",
            "*.sqlite-wal",
            "*.sqlite-shm",
            "*.sqlite-journal",
            "*.sqlite3",
            "*.sqlite3-wal",
            "*.sqlite3-shm",
            "*.sqlite3-journal"
         ),
         SubmitSet.Rule.of("*.log", ".npmrc"),
         SubmitSet.Rule.of("package-lock.json", "npm-shrinkwrap.json", "yarn.lock", "pnpm-lock.yaml", "bun.lock", "bun.lockb"),
         SubmitSet.Rule.of("*.tsbuildinfo", "vite.config.*.timestamp-*.mjs"),
         SubmitSet.Rule.of("*.xlsx", "*.xls", "*.pdf", "*.pptx", "*.docx"),
         SubmitSet.Rule.of("~$*", ".~lock.*#"),
         SubmitSet.Rule.of("*.zip", "*.tgz", "*.tar", "*.gz", "*.7z"),
         CLAUDE_LOCAL_SETTINGS,
         TASK_CONTEXT,
         SubmitSet.Rule.of("*.pyc", "*.iml", ".ds_store", "thumbs.db", "desktop.ini"),
         SubmitSet.Rule.of("**/data/backup-catalog.json")
      )
      .binary(
         "wav",
         "mp3",
         "ogg",
         "oga",
         "webm",
         "m4a",
         "aac",
         "flac",
         "mp4",
         "mov",
         "png",
         "jpg",
         "jpeg",
         "gif",
         "webp",
         "avif",
         "ico",
         "bmp",
         "woff",
         "woff2",
         "ttf",
         "otf",
         "eot"
      )
      .sizeLimit(
         102400L,
         SESSION_LOG_ANY_SIZE,
         SubmitSet.Rule.of("*.ts", "*.mts", "*.cts"),
         SubmitSet.Rule.of("/api-check.json", "/report/**", "/*.md", "/*.txt", "/public/catalog.json"),
         SubmitSet.Rule.of("/*.json").except("/package-lock.json")
      )
      .readsFromDisk()
      .order(
         SubmitSet.Stage.of("api-check", SubmitSet.Rule.of("/api-check.json")),
         SubmitSet.Stage.of(
            "answers",
            SubmitSet.Rule.of("/report/**", "/*.md", "/*.txt", "/public/catalog.json"),
            SubmitSet.Rule.of("/*.json").except("/package*.json", "/tsconfig*.json", "/.mcp.json")
         ),
         SubmitSet.Stage.of(
            "small-answers",
            SubmitSet.Rule.of(
               "/tasks/*.md",
               "/spec/*.md",
               "/.mcp.json",
               "/.env.example",
               "/.gitignore",
               "/.claude/settings.json",
               "/package.json",
               "/tsconfig*.json",
               "/vite.config.ts",
               "/index.html",
               "/schema.sql"
            )
         ),
         SubmitSet.Stage.of("tests", SubmitSet.Rule.of("/tests/**")),
         SubmitSet.Stage.sessionLog(),
         SubmitSet.Stage.of("code", SubmitSet.Rule.of("*.ts")),
         SubmitSet.Stage.rest()
      )
      .build();
   public static final SubmitSet PHP_2026 = SubmitSet.builder("PHP_2026")
      .closedAnywhere(
         "vendor",
         "node_modules",
         "storage",
         "uploads",
         "wp-admin",
         "wp-includes",
         "backups",
         ".playwright-mcp",
         ".git",
         ".idea",
         ".vscode",
         ".venv",
         "venv",
         "__pycache__",
         ".phpunit.cache",
         "target",
         "build",
         "out",
         ".gradle"
      )
      .closedAtAnyDepth("**/bootstrap/cache")
      .closedAtAnyDepth("**/wp-content/plugins/woocommerce")
      .closedAtAnyDepth("**/wp-content/upgrade")
      .closedAtAnyDepth("**/wp-content/cache")
      .closedAtAnyDepth("**/wp-content/languages")
      .closedFromRoot("/.claude/worktrees")
      .refuse(
         SubmitSet.Rule.of(".env", ".env.*").except(".env.example"),
         SubmitSet.Rule.of(".phpunit.result.cache", "composer.lock", "*.phar", "package-lock.json", "yarn.lock", "pnpm-lock.yaml"),
         SubmitSet.Rule.of(
            "*.db",
            "*.db-wal",
            "*.db-shm",
            "*.db-journal",
            "*.sqlite",
            "*.sqlite-wal",
            "*.sqlite-shm",
            "*.sqlite-journal",
            "*.sqlite3",
            "*.sqlite3-wal",
            "*.sqlite3-shm",
            "*.sqlite3-journal"
         ),
         SubmitSet.Rule.of(
            "wp-activate.php",
            "wp-blog-header.php",
            "wp-comments-post.php",
            "wp-config-sample.php",
            "wp-cron.php",
            "wp-links-opml.php",
            "wp-load.php",
            "wp-login.php",
            "wp-mail.php",
            "wp-settings.php",
            "wp-signup.php",
            "wp-trackback.php",
            "xmlrpc.php",
            "license.txt",
            "readme.html"
         ),
         SubmitSet.Rule.of("*.zip", "*.tgz", "*.tar", "*.gz", "*.7z"),
         SubmitSet.Rule.of("*.xlsx", "*.xls", "*.pdf", "*.pptx", "*.docx", "*.ttf", "*.otf", "*.woff", "*.woff2", "*.eot", "*.b64"),
         SubmitSet.Rule.of("~$*", ".~lock.*#", "*.swp", "*~"),
         CLAUDE_LOCAL_SETTINGS,
         TASK_CONTEXT,
         SubmitSet.Rule.of("*.iml", ".ds_store", "thumbs.db", "desktop.ini")
      )
      .binary("png", "jpg", "jpeg", "gif", "webp", "avif", "ico", "bmp")
      .sizeLimit(102400L, SESSION_LOG_ANY_SIZE, SubmitSet.Rule.of("/report/**", "/evidence/**", "/*.md", "/*.txt"))
      .readsFromDisk()
      .order(
         SubmitSet.Stage.of("answer", SubmitSet.Rule.of("/report/**", "/evidence/**", "/*.md", "/*.txt", "debug.log")),
         SubmitSet.Stage.of(
            "config",
            SubmitSet.Rule.of("/composer.json", "/.gitignore", "/.mcp.json", "/phpunit.xml", "/phpunit.xml.dist", "/.env.example", "/.claude/settings.json")
         ),
         SubmitSet.Stage.of("tests", SubmitSet.Rule.of("/tests/**")),
         SubmitSet.Stage.sessionLog(),
         SubmitSet.Stage.of("code", SubmitSet.Rule.of("*.php", "*.phtml")),
         SubmitSet.Stage.rest()
      )
      .build();
   public static final SubmitSet DATA_ANALYTICS_2026 = SubmitSet.builder("DATA_ANALYTICS_2026")
      .closedAnywhere(".pbi", "staticresources", ".git", ".idea", ".claude", "node_modules", ".venv", "venv", "__pycache__")
      .unsentFromRoot("/inbox")
      .unsentFromRoot("/versions")
      .refuse(SubmitSet.Rule.of("~$*", ".~lock.*#", "*.xlk", "desktop.ini", ".ds_store", "thumbs.db"), TASK_CONTEXT)
      .binary("pdf", "abf")
      .sizeLimit(
         102400L,
         SESSION_LOG_ANY_SIZE,
         SubmitSet.Rule.of("*.xlsx", "*.xlsm", "*.pbip", "*.txt", "*.md", "*.m"),
         SubmitSet.Rule.of(
            "**/*.report/definition.pbir",
            "**/*.report/definition/**",
            "**/*.report/report.json",
            "**/*.semanticmodel/definition.pbism",
            "**/*.semanticmodel/definition/**"
         )
      )
      .readsFromDisk()
      .order(
         SubmitSet.Stage.of("answer", SubmitSet.Rule.of("/answer.txt")),
         SubmitSet.Stage.of("answers", SubmitSet.Rule.of("/result.txt", "/flow.txt", "*.m")),
         SubmitSet.Stage.of("books", SubmitSet.Rule.of("*.xlsx", "*.xlsm")),
         SubmitSet.Stage.of(
            "power-bi",
            SubmitSet.Rule.of(
               "*.pbip",
               "**/*.report/definition.pbir",
               "**/*.report/definition/**",
               "**/*.report/report.json",
               "**/*.semanticmodel/definition.pbism",
               "**/*.semanticmodel/definition/**"
            )
         ),
         SubmitSet.Stage.of("claude-md", SubmitSet.Rule.of("/claude.md")),
         SubmitSet.Stage.of("csv", SubmitSet.Rule.of("*.csv")),
         SubmitSet.Stage.sessionLog(),
         SubmitSet.Stage.rest()
      )
      .build();

   private SubmitSets() {
   }
}
