package com.homework.plugin.service.shared;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Path;

public sealed interface SettingsReadResult permits SettingsReadResult.Ok, SettingsReadResult.Missing, SettingsReadResult.Broken, SettingsReadResult.Denied {
   record Broken(Path backup) implements SettingsReadResult {
   }

   record Denied() implements SettingsReadResult {
   }

   record Missing() implements SettingsReadResult {
   }

   record Ok(ObjectNode settings) implements SettingsReadResult {
   }
}
