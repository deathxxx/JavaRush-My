package com.homework.plugin.service;

import com.homework.plugin.client.PersistentCookieStore;
import com.homework.plugin.service.lang.LinkDownload;
import com.homework.plugin.util.PluginUnload;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.PathManager;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.progress.Task.Backgroundable;
import com.intellij.openapi.project.Project;
import com.intellij.util.io.HttpRequests;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class LinkFetch {
   static final String STAGING_DIR = "jr-links";
   static final int CONNECT_TIMEOUT_MILLIS = 15000;
   static final int READ_TIMEOUT_MILLIS = 60000;
   static final LinkDownload.Fetch HTTP = (url, body) -> PersistentCookieStore.withoutCookies(
      () -> HttpRequests.request(url).productNameAsUserAgent().connectTimeout(15000).readTimeout(60000).connect(request -> {
         body.read(request.getInputStream());
         return null;
      })
   );

   private LinkFetch() {
   }

   static Path staging() {
      return Path.of(PathManager.getTempPath(), "jr-links");
   }

   public static void start(
      Project project, String title, List<LinkDownload.Link> links, Path taskRoot, long generation, Consumer<List<LinkDownload.Result>> onDone, Logger log
   ) {
      if (!links.isEmpty()) {
         ApplicationManager.getApplication()
            .invokeLater(
               () -> {
                  if (project.isDisposed()) {
                     log.log(Level.INFO, "links are not fetched: the project is closed (" + links.size() + " link(s))");
                  } else {
                     ProgressManager.getInstance()
                        .run(
                           new Backgroundable(project, title, true) {
                              public void run(ProgressIndicator indicator) {
                                 List<LinkDownload.Result> results = LinkDownload.fetchAll(
                                    links,
                                    taskRoot,
                                    generation,
                                    LinkFetch.staging(),
                                    LinkFetch.HTTP,
                                    () -> indicator.isCanceled() || LinkDownload.generation(taskRoot) != generation,
                                    System.currentTimeMillis(),
                                    log
                                 );

                                 try {
                                    onDone.accept(results);
                                 } catch (ProcessCanceledException cancelled) {
                                    throw cancelled;
                                 } catch (RuntimeException e) {
                                    log.log(Level.INFO, "link results are not shown: " + e);
                                 }
                              }
                           }
                        );
                  }
               },
               PluginUnload.EXPIRED
            );
      }
   }

   public static void stage(
      Project project, String title, List<LinkDownload.Link> links, Path taskRoot, long generation, Consumer<List<LinkDownload.Staged>> onDone, Logger log
   ) {
      ApplicationManager.getApplication()
         .invokeLater(
            () -> {
               if (project.isDisposed()) {
                  log.log(Level.INFO, "links are not staged: the project is closed (" + links.size() + " link(s))");
               } else {
                  ProgressManager.getInstance()
                     .run(
                        new Backgroundable(project, title, true) {
                           public void run(ProgressIndicator indicator) {
                              List<LinkDownload.Staged> staged = LinkDownload.stageAll(
                                 links,
                                 LinkFetch.staging(),
                                 LinkFetch.HTTP,
                                 () -> indicator.isCanceled() || LinkDownload.generation(taskRoot) != generation,
                                 System.currentTimeMillis(),
                                 log
                              );

                              try {
                                 onDone.accept(staged);
                              } catch (ProcessCanceledException cancelled) {
                                 throw cancelled;
                              } catch (RuntimeException e) {
                                 log.log(Level.INFO, "staged links are not written: " + e);
                              } finally {
                                 LinkDownload.release(staged);
                              }
                           }
                        }
                     );
               }
            },
            PluginUnload.EXPIRED
         );
   }
}
