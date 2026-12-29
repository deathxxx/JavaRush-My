package com.homework.plugin.mentor;

import com.fasterxml.jackson.databind.JsonNode;
import com.homework.plugin.log.LoggerService;
import com.homework.plugin.northpanel.TaskButtons;
import com.homework.plugin.service.PluginRegistry;
import com.homework.plugin.service.PluginServiceProvider;
import com.homework.plugin.service.PluginToolWindowManager;
import com.homework.plugin.service.PropertiesPersistenceService;
import com.homework.plugin.service.TaskDispatcher;
import com.homework.plugin.service.lang.PluginPlatformService;
import com.homework.plugin.service.lang.TaskFilesService;
import com.homework.plugin.task.Task;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.LogicalPosition;
import com.intellij.openapi.editor.SelectionModel;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.WindowManager;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpHeaderValues;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.handler.codec.http.QueryStringDecoder;
import java.awt.Window;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.logging.Level;
import java.util.stream.Stream;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.ide.HttpRequestHandler;

public final class MentorApiService extends HttpRequestHandler {
   private static final String PREFIX = "/api/javarush-ai/";
   static final String TERMINAL = "Terminal";

   public boolean isSupported(@NotNull FullHttpRequest request) {
      return (request.method() == HttpMethod.GET || request.method() == HttpMethod.POST) && request.uri().startsWith("/api/javarush-ai/");
   }

   public boolean process(@NotNull QueryStringDecoder urlDecoder, @NotNull FullHttpRequest request, @NotNull ChannelHandlerContext context) {
      try {
         MentorApi.Gate gate = MentorApi.gate(
            MentorAnnounce.enabled(),
            request.headers().get(HttpHeaderNames.ORIGIN),
            request.headers().get(HttpHeaderNames.REFERER),
            loopback(context.channel().remoteAddress()),
            request.headers().get(HttpHeaderNames.AUTHORIZATION),
            MentorAnnounce.token()
         );
         if (gate != MentorApi.Gate.PASS) {
            reply(context, HttpResponseStatus.valueOf(gate.status), MentorApi.refusal(gate.code));
            return true;
         }

         String command = MentorApi.command(request.uri());
         if ("focus".equals(command)) {
            focus(context);
            return true;
         }

         if ("open".equals(command)
            || "highlight".equals(command)
            || "condition".equals(command)
            || "validate".equals(command)
            || "run".equals(command)
            || "style".equals(command)
            || "openTask".equals(command)
            || "input".equals(command)
            || "nextTask".equals(command)
            || "openNext".equals(command)) {
            if (request.method() != HttpMethod.POST) {
               reply(context, HttpResponseStatus.METHOD_NOT_ALLOWED, MentorApi.refusal("NOT_SUPPORTED"));
            } else if (request.content().readableBytes() > 65536) {
               reply(context, HttpResponseStatus.REQUEST_ENTITY_TOO_LARGE, MentorApi.refusal("TOO_LARGE"));
            } else {
               act(context, command, MentorApi.body(request.content().toString(StandardCharsets.UTF_8)));
            }

            return true;
         }

         String var10000;
         if (command == null) {
            var10000 = null;
         } else {
            switch (command) {
               case "info":
                  var10000 = MentorAnnounce.info();
                  break;
               case "task":
                  var10000 = MentorApi.task(task());
                  break;
               default:
                  var10000 = null;
            }
         }

         String body = var10000;
         if (body == null) {
            reply(context, HttpResponseStatus.NOT_FOUND, MentorApi.refusal("NOT_SUPPORTED"));
         } else {
            reply(context, HttpResponseStatus.OK, body);
         }
      } catch (RuntimeException | LinkageError e) {
         failed(context, request.uri(), e);
      }

      return true;
   }

   static boolean loopback(SocketAddress address) {
      return address instanceof InetSocketAddress inet && inet.getAddress() != null && inet.getAddress().isLoopbackAddress();
   }

   private static void failed(ChannelHandlerContext context, String uri, Throwable e) {
      try {
         ((LoggerService)ApplicationManager.getApplication().getService(LoggerService.class)).getLogger().log(Level.INFO, "Mentor API failed: " + uri, e);
         reply(context, HttpResponseStatus.INTERNAL_SERVER_ERROR, MentorApi.refusal("ERROR"));
      } catch (RuntimeException | LinkageError var4) {
      }
   }

   private static void reply(ChannelHandlerContext context, HttpResponseStatus status, String json) {
      byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
      DefaultFullHttpResponse response = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, status, Unpooled.wrappedBuffer(bytes));
      response.headers().set(HttpHeaderNames.CONTENT_TYPE, "application/json; charset=utf-8");
      response.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, bytes.length);
      response.headers().set(HttpHeaderNames.CACHE_CONTROL, "no-cache, no-store");
      response.headers().set(HttpHeaderNames.CONNECTION, HttpHeaderValues.CLOSE);
      context.channel().writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
   }

   private static MentorApi.TaskView task() {
      Task task = ((TaskDispatcher)ApplicationManager.getApplication().getService(TaskDispatcher.class)).peekCurrentTask();
      if (task == null) {
         return null;
      }

      PluginServiceProvider provider = (PluginServiceProvider)ApplicationManager.getApplication().getService(PluginServiceProvider.class);
      TaskFilesService files = provider.getService(TaskFilesService.class);
      Path dir = files == null ? null : files.getTaskFilesRootPath(task);
      PropertiesPersistenceService settings = (PropertiesPersistenceService)ApplicationManager.getApplication().getService(PersistentStateComponent.class);
      String key = TaskButtons.keyOf(task);
      TaskButtons.Shown shown = TaskButtons.asksFolder(key)
         ? TaskButtons.forTask(settings.getProfessionOrUnknown(), TaskButtons.platformOf(provider.getService(PluginPlatformService.class)), key, rootNames(dir))
         : TaskButtons.forTask(settings.getProfessionOrUnknown(), TaskButtons.platformOf(provider.getService(PluginPlatformService.class)), key, false);
      List<String> buttons = new ArrayList<>(List.of("validate", "solution", "help"));
      if (shown.run()) {
         buttons.add("run");
      }

      if (shown.debug()) {
         buttons.add("debug");
      }

      if (shown.styleCheck()) {
         buttons.add("style");
      }

      return new MentorApi.TaskView(task.getKey(), task.getTitle(), dir == null ? null : dir.toString(), buttons);
   }

   private static Collection<String> rootNames(Path dir) {
      List<String> names = new ArrayList<>();
      if (dir == null) {
         return names;
      }

      try (Stream<Path> children = Files.list(dir)) {
         children.forEach(child -> names.add(child.getFileName().toString()));
      } catch (IOException | RuntimeException var7) {
      }

      return names;
   }

   private static void focus(ChannelHandlerContext context) {
      Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
      if (project != null && !project.isDisposed()) {
         PluginToolWindowManager.lookLater(
            project,
            "Terminal",
            terminal -> {
               try {
                  reply(
                     context,
                     HttpResponseStatus.OK,
                     MentorApi.focus((MentorApi.FocusView)ReadAction.compute(() -> focusOf(project)), terminalOf(project, terminal))
                  );
               } catch (RuntimeException | LinkageError e) {
                  failed(context, "focus", e);
               }
            }
         );
      } else {
         reply(context, HttpResponseStatus.OK, MentorApi.refusal("NO_PROJECT"));
      }
   }

   private static void act(ChannelHandlerContext context, String command, JsonNode body) {
      Project project = ((PluginRegistry)ApplicationManager.getApplication().getService(PluginRegistry.class)).getCurrentProject();
      if (project != null && !project.isDisposed()) {
         String file = body.path("file").asText(null);
         MentorApi.TaskView view = !"run".equals(command) && !"style".equals(command) ? null : task();
         ApplicationManager.getApplication()
            .invokeLater(
               () -> {
                  if (context.channel().isActive()) {
                     try {
                        String answer = switch (command) {
                           case "open" -> MentorApi.refusal(MentorShow.open(project, file, body.path("line").asInt(0)));
                           case "highlight" -> MentorApi.refusal(
                              MentorShow.highlight(project, file, body.path("from").asInt(0), body.path("to").asInt(0), body.path("note").asText(null))
                           );
                           case "validate" -> MentorLevers.validate(body.path("key").asText(null), body.path("by").asText(null));
                           case "openTask" -> MentorLevers.openTask(body.path("key").asText(null), later -> reply(context, HttpResponseStatus.OK, later));
                           case "run" -> MentorLevers.run(body.path("key").asText(null), view);
                           case "style" -> MentorLevers.style(body.path("key").asText(null), view);
                           case "input" -> MentorLevers.input(body.path("key").asText(null), body.path("text").asText(null));
                           case "nextTask" -> MentorLevers.nextTask(body.path("key").asText(null), later -> reply(context, HttpResponseStatus.OK, later));
                           case "openNext" -> MentorLevers.openNext(body.path("key").asText(null));
                           default -> MentorApi.refusal(MentorShow.condition());
                        };
                        if (answer != null) {
                           reply(context, HttpResponseStatus.OK, answer);
                        }
                     } catch (RuntimeException | LinkageError e) {
                        failed(context, command, e);
                     }
                  }
               },
               ModalityState.nonModal(),
               PluginUnload.or(project.getDisposed())
            );
      } else {
         reply(context, HttpResponseStatus.OK, MentorApi.refusal("NO_PROJECT"));
      }
   }

   static MentorApi.TerminalView terminalOf(Project project, ToolWindow terminal) {
      Boolean frame = null;
      Boolean visible = null;
      Boolean focused = null;

      try {
         Window window = WindowManager.getInstance().getFrame(project);
         frame = window == null ? null : window.isActive();
      } catch (RuntimeException | LinkageError var6) {
      }

      try {
         visible = terminal != null && terminal.isVisible();
         focused = terminal != null && terminal.isActive();
      } catch (RuntimeException | LinkageError var7) {
      }

      return new MentorApi.TerminalView(frame, visible, focused);
   }

   private static MentorApi.FocusView focusOf(Project project) {
      if (project.isDisposed()) {
         return null;
      }

      Editor editor = FileEditorManager.getInstance(project).getSelectedTextEditor();
      if (editor == null) {
         return null;
      }

      Document document = editor.getDocument();
      VirtualFile file = FileDocumentManager.getInstance().getFile(document);
      if (file == null) {
         return null;
      }

      int caret = editor.getCaretModel().getLogicalPosition().line + 1;
      SelectionModel selection = editor.getSelectionModel();
      String text = selection.hasSelection() ? selection.getSelectedText() : null;
      int from = 0;
      int to = 0;
      if (text != null) {
         from = document.getLineNumber(selection.getSelectionStart()) + 1;
         LogicalPosition end = editor.offsetToLogicalPosition(selection.getSelectionEnd());
         to = MentorApi.selectionLastLine(end.line + 1, end.column, from);
      }

      return new MentorApi.FocusView(MentorApi.relative(project.getBasePath(), file.getPath()), caret, text, from, to);
   }
}
