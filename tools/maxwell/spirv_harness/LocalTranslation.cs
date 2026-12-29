// Local on-demand translation of the player's Maxwell shader code. Adapted from nxdevxz/p4g-android (MIT).
// No game shader is embedded here.
using System;
using System.IO;
using System.Runtime.InteropServices;
using System.Text;

namespace SpirvHarness
{
    static partial class Program
    {
        internal static unsafe int TranslateLocal(byte* codePointer, int codeSize, byte* controlPointer,
            int controlSize, byte* outputPointer, byte* resourcesPointer, byte* errorPointer, int errorSize)
        {
            try
            {
                if (codePointer == null || controlPointer == null || outputPointer == null || resourcesPointer == null ||
                    codeSize < 8 || codeSize > 16 * 1024 * 1024 || controlSize < 0x758 || controlSize > 0x880)
                    throw new ArgumentException("Invalid Maxwell shader input.");
                byte[] code = new ReadOnlySpan<byte>(codePointer, codeSize).ToArray();
                byte[] control = new ReadOnlySpan<byte>(controlPointer, controlSize).ToArray();
                int start = BitConverter.ToInt32(control, 0x708);
                int constantOffset = BitConverter.ToInt32(control, 0x700);
                int constantSize = BitConverter.ToInt32(control, 0x6fc);
                if (BitConverter.ToUInt32(control, 0) != 0x98761234 ||
                    BitConverter.ToInt32(control, 0x704) != codeSize || start < 0 || start > codeSize - 8 ||
                    constantOffset < 0 || constantSize < 0 || (long)constantOffset + constantSize > codeSize ||
                    (start != 0 && codeSize - start < 0x50))
                    throw new ArgumentException("Invalid Maxwell control section.");
                string output = Marshal.PtrToStringUTF8((IntPtr)outputPointer);
                string resources = Marshal.PtrToStringUTF8((IntPtr)resourcesPointer);
                Result result = Translate(code, control, out byte[] spirv);
                if (spirv == null || spirv.Length < 20 || spirv.Length % 4 != 0 || BitConverter.ToUInt32(spirv) != 0x07230203)
                    throw new InvalidOperationException("Shader translation failed: " + result.Error);
                // Metadata is committed first; SPIR-V is the final validity marker.
                AtomicWrite(resources, new UTF8Encoding(false).GetBytes(result.Resources));
                AtomicWrite(output, spirv);
                if (errorPointer != null && errorSize > 0) errorPointer[0] = 0;
                return 0;
            }
            catch (Exception exception)
            {
                if (errorPointer != null && errorSize > 0)
                {
                    byte[] text = Encoding.UTF8.GetBytes(exception.Message);
                    int size = Math.Min(text.Length, errorSize - 1);
                    new ReadOnlySpan<byte>(text, 0, size).CopyTo(new Span<byte>(errorPointer, size));
                    errorPointer[size] = 0;
                }
                return 1;
            }
        }

        static void AtomicWrite(string target, byte[] data)
        {
            string temporary = target + ".new-" + Guid.NewGuid().ToString("N");
            try
            {
                using (FileStream file = new(temporary, FileMode.CreateNew, FileAccess.Write, FileShare.None))
                {
                    file.Write(data);
                    file.Flush(true);
                }
                File.Move(temporary, target, true);
            }
            finally { if (File.Exists(temporary)) File.Delete(temporary); }
        }
    }

    static unsafe class LocalExports
    {
        [UnmanagedCallersOnly(EntryPoint = "spirv_harness_api_version")]
        static int Version() => 1;

        [UnmanagedCallersOnly(EntryPoint = "spirv_harness_translate")]
        static int Translate(byte* code, int size, byte* control, int controlSize,
            byte* output, byte* resources, byte* error, int errorSize) =>
            Program.TranslateLocal(code, size, control, controlSize, output, resources, error, errorSize);
    }
}
