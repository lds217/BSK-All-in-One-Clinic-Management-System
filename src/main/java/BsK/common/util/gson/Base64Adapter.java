package BsK.common.util.gson;

import com.google.gson.JsonSyntaxException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.util.Base64;

/** Writes byte arrays (images, PDFs) as Base64 text. Gson's default is a list of numbers, one per byte. */
final class Base64Adapter extends TypeAdapter<byte[]> {

  @Override
  public void write(JsonWriter out, byte[] data) throws IOException {
    out.value(Base64.getEncoder().encodeToString(data));
  }

  @Override
  public byte[] read(JsonReader in) throws IOException {
    try {
      return Base64.getDecoder().decode(in.nextString());
    } catch (IllegalArgumentException e) {
      throw new JsonSyntaxException("Invalid Base64 data", e);
    }
  }
}
