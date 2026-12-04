package dev.eths.legacytab.util;

import com.github.retrooper.packetevents.protocol.player.TextureProperty;
import com.github.retrooper.packetevents.util.MojangAPIUtil;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NonNull;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** A signed skin texture. Use one of the built-in skins, or {@link #fetch(UUID)} a player's skin. */
@Getter
public final class Skin {

    private static final int MAX_CACHE_SIZE = 2048;
    private static final ConcurrentHashMap<UUID, CompletableFuture<Skin>> CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentLinkedQueue<UUID> CACHE_ORDER = new ConcurrentLinkedQueue<>();
    private static final Executor LOOKUP_EXECUTOR = createLookupExecutor();

    public static final Skin LIGHT_GRAY = new Skin(
            "eyJ0aW1lc3RhbXAiOjE0MTEyNjg3OTI3NjUsInByb2ZpbGVJZCI6IjNmYmVjN2RkMGE1ZjQwYmY5ZDExODg1YTU0NTA3MTEyIiwicHJvZmlsZU5hbWUiOiJsYXN0X3VzZXJuYW1lIiwidGV4dHVyZXMiOnsiU0tJTiI6eyJ1cmwiOiJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzg0N2I1Mjc5OTg0NjUxNTRhZDZjMjM4YTFlM2MyZGQzZTMyOTY1MzUyZTNhNjRmMzZlMTZhOTQwNWFiOCJ9fX0=",
            "u8sG8tlbmiekrfAdQjy4nXIcCfNdnUZzXSx9BE1X5K27NiUvE1dDNIeBBSPdZzQG1kHGijuokuHPdNi/KXHZkQM7OJ4aCu5JiUoOY28uz3wZhW4D+KG3dH4ei5ww2KwvjcqVL7LFKfr/ONU5Hvi7MIIty1eKpoGDYpWj3WjnbN4ye5Zo88I2ZEkP1wBw2eDDN4P3YEDYTumQndcbXFPuRRTntoGdZq3N5EBKfDZxlw4L3pgkcSLU5rWkd5UH4ZUOHAP/VaJ04mpFLsFXzzdU4xNZ5fthCwxwVBNLtHRWO26k/qcVBzvEXtKGFJmxfLGCzXScET/OjUBak/JEkkRG2m+kpmBMgFRNtjyZgQ1w08U6HHnLTiAiio3JswPlW5v56pGWRHQT5XWSkfnrXDalxtSmPnB5LmacpIImKgL8V9wLnWvBzI7SHjlyQbbgd+kUOkLlu7+717ySDEJwsFJekfuR6N/rpcYgNZYrxDwe4w57uDPlwNL6cJPfNUHV7WEbIU1pMgxsxaXe8WSvV87qLsR7H06xocl2C0JFfe2jZR4Zh3k9xzEnfCeFKBgGb4lrOWBu1eDWYgtKV67M2Y+B3W5pjuAjwAxn0waODtEn/3jKPbc/sxbPvljUCw65X+ok0UUN1eOwXV5l2EGzn05t3Yhwq19/GxARg63ISGE8CKw="
    );

    public static final Skin RED = new Skin(
            "ewogICJ0aW1lc3RhbXAiIDogMTYxNTMxNTk5ODIwMiwKICAicHJvZmlsZUlkIiA6ICIyNzc1MmQ2ZTUyYmM0MzVjYmNhOWQ5NzY1MjQ2YWNhNSIsCiAgInByb2ZpbGVOYW1lIiA6ICJkZW1pbWVkIiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlL2U4NzM3MWE2YzA3NmU2YmZlMjRmZjYwMGE3YTkzNjRkNTJiOTQ1N2E2YmQyODhjZWRlNmUzYjM1ZjFkNjJmNTciLAogICAgICAibWV0YWRhdGEiIDogewogICAgICAgICJtb2RlbCIgOiAic2xpbSIKICAgICAgfQogICAgfQogIH0KfQ==",
            "u/WkOgfNmrKDhQHd8ZUEXGP2T5dWY9aW80slkclthButy01+I3V1WPvhevju6MSRuCPIXGSoChL4CtwUfLLOy7Oa9EgjuiysOAFQ1StiPeovyauLF6KTHGExY5Q/aPBqt95xspu4D4iiBMolpOFDUUO134dkaw28WQZ4qM3KhcEUVLEZoRxg0DgQKNNEptZ5ymWrtMBjmqfrMLOYEvw9mhuwzxOSx1MiWfINVIWNOpgFjRFuznRiPCYl81Tn5eBJbUfGWlwUoq+tEi6OpGwXi7McfYfnep10T/cGItAbUeoSc+v5aIrV1zf10Mg0d8Kxrf4a/76u0e16yJHhwfGqaL2ama6IUZRjBxYLGRZr5iC7o+619HNCaJTfH2EZSvu3bqddqdEy8gby5YR2xO9A02CitBw1mMqpuUVQbdfphnPWUBuGzwNcr8jIPkQhYUE4UdLxd3LpsIqZ6eRhvhi4MFDxTQsHd2j6L4cNz3eTRfmomL2xfHvREL55l49u8GPn249CQJNg+1ttgeAbyVjCHwxswoqjzAbZagr5RTciCA4iUibdYa+V0/saXsMJQPOobgTjBVo/+2Pbz0RtT6Ac2XdnQiL/NH0C4fajN8+PiWbb0BIhcU9kpGNfhBjEGVqFQOKS6ppARX/jtf9kZaBJAdRa5ggjDjxjpdfXKREyU8k="
    );

    public static final Skin YELLOW_ICON = new Skin(
            "ewogICJ0aW1lc3RhbXAiIDogMTY0OTk3OTYzNDA4NCwKICAicHJvZmlsZUlkIiA6ICJmMTA0NzMxZjljYTU0NmI0OTkzNjM4NTlkZWY5N2NjNiIsCiAgInByb2ZpbGVOYW1lIiA6ICJ6aWFkODciLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZGVlODU0NmZlZjI4MmQ4NjkzYmM1YjA0MjQxNGY1N2U0MThjMjFiMTc1MGEwOTU0ZjMyMzU2N2UyMWQzNzUyMSIsCiAgICAgICJtZXRhZGF0YSIgOiB7CiAgICAgICAgIm1vZGVsIiA6ICJzbGltIgogICAgICB9CiAgICB9CiAgfQp9",
            "gIzOK+82VUGyXS4FeyAp0ZRypZEyUPLnVpRoPPajx1lKlmjNgAJdpaBnEsa1RJDnJ09ATEvWBDm9Ma6oRlHPKeHvA9MJU5SudwXat3bnH49C5uo/35Dhrj3cvYggJJyGAVk3728Bv7SifJDsL4+lj2mNMeRDs03xW/QMWIYfE8peeLkiOxRbA41Tn0Ud9nqjC/ZzaJwrM2E+bgsCYy+5gxe91oSjJfLTgUbLB9wgoV4b/xd8x9jk5k8/1QexaXDN+yk09Vf+im3W+rAUD9baWDY1r6L/dlORbVyOdVckdaddjpNSvZRrpYreuuNcAQqdgHgaoKURPSTWaFV1vTBlwg744OXzicgk2lJdFZVH8WHX5NoITWbKOBqe88RhkYV4caXe5o7DPg9Bw0G3yMw6HJ4F598GsWky2LA9xahaD5uttkSaxjH/pxUBYAWBR2Bqe52cGDiBR56SFs5hj80Vb1/IeKP5zsQjB1s/FOdwu4bohroOtevnnvBA96ymkIWE01H78Z1NbLjwWjCE4Im3Q5VDlruJUftB4wfahreq7J0KWQM6F8zIkI765R8XJYxwQcVOk+/L17/sGPa0iWjk30EJLyxGVd+XV9uCLqwJLcZf0ZzFTs7Gv2SrWNXYnqNuFfROH6Mh/d9YRr5mjYk7db9JWIK3Q4Z1NS8TJHW2YQU="
    );

    public static final Skin GREEN_ICON = new Skin(
            "ewogICJ0aW1lc3RhbXAiIDogMTY0OTk4MDU2MTM0OCwKICAicHJvZmlsZUlkIiA6ICIzYWJkYjI5ZDI2MTU0YTAxOWEzZWQ3OGRlMzI4OWUxNCIsCiAgInByb2ZpbGVOYW1lIiA6ICJFcmljSHViZXIiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvN2ViZDQ1MzU0MTVhNzBhYTljOGQyZmUyMGZhODhkZmM4YTkwOGYwMjZmMDliZWFmZTJlMmNmNmMwZTEyNjVjYyIsCiAgICAgICJtZXRhZGF0YSIgOiB7CiAgICAgICAgIm1vZGVsIiA6ICJzbGltIgogICAgICB9CiAgICB9CiAgfQp9",
            "MBVWt3fGYwJzjri84b2V3U/U28E+OlHg5wlEuPzn8gglwhBYvOB/0/+zxYTX7+tHT27ATX5O9pfsMbqDEShWYaFSLODtU01BTajVACqDnlY0Zll1vtnOuCJtX7WCWAt342REjKASDzqxVyqknDxNduE+nD0qvBK4xTvptXXOMmK+uJnG0mZ3cMLHFJRLkAC04QE1BXggN3PObt8h1+3RvkkWvuImqT6NixOQ+OaUtP5SGhjYCqYPsgW/IVEvKU3SoIVXZRB2889V2cYJp3yWvF81+ZUccx7fhf7wm3bgPP6RvUH2H4FM3yARlA3wU5JJSuMz5pB+Nl9QdDQhug6nTl1EXM+QvKrNaMP3VAohg3gTOli/1SkjpgjYFENX9KbnsLojrHuxj/prMsiVgy7di5PvLBIgnQnRX+jgadpB6bWRoCPuvM+5uboOgXpFUWW+vgYNnxKpnqkj5YkHGxyM4uaP7M43+aWkDChxlTowuNnzg9cgsQ34+UToP62MVLfKeOa0t7SEr7msGTYHWA0ts0B8eo8hD0IBMOWrJNBOuMfsgK+lwiOsRrXaCbjpptRjvt6B6wiPLCBL1oa9alBl+7qSRn8unmPq+QlIAdfCO3+YhRsAsF7+c/nbTc3FuI0hovNpdY5QtsCxxcsi770niortxZDQ2CjG7apoutWqLps="
    );

    public static final Skin DEAD = new Skin(
            "ewogICJ0aW1lc3RhbXAiIDogMTU5MjQwNTg0OTI0NywKICAicHJvZmlsZUlkIiA6ICI4ODQ0ZDJiMWM2YjY0MmVkYTYxNTNjNGEyY2I3YTU5NiIsCiAgInByb2ZpbGVOYW1lIiA6ICJUYW52dmVyIiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlL2ExMzEyYjljNzM2NTJhMTMwN2YxOTQ5NzExMmIyMzM4ZmM3ZmNlMTJiOTMyZTMxMjYyZWI0N2FlMTEwZTM5YTMiCiAgICB9CiAgfQp9",
            "IF70LBnEBPILUQjE+DomO6g4AAJ8gh6xQHSMrkCnK9Yw2byBC5C3Ob7YB8CxCPwrqxtXV039VVJ68r4GsnW7t7LT6yjE6eDo7rS0WGu8O0i1Bi3o//HycIKe2VXgOKwqJPA0iXD8950eT4M0+iWvAPy9yN2W6LSWuHPl5M6SPrNuQ41kzIA8nV7ufMBeSzSBYhSNEYFMx6ggrJ4R88acjlMA3ELoyTS2Nd6FhYg+kGuKKsdjX4IQvD5uALIZbfNsyfQGGp4RkZ/X+E1jnSiSGH2VozqUuTgshNz34SEJOl0n5LO8D7eVIrgSYWWr0N2vHmv5RwK4z956OvXvnX6BrZsDJEFgOUJx/XeHNCjGN+clIVm70IpairungJJ50xJEYzN7BtK3bJoOEKUs5snBIm6I6UDQeNDXNLEo2UwcjJdkr+Nx1/D73D9IywR/rs6DPefLH/kDe/L5FH+VudHGSGOYLt6ErYy71RBELTt8WoAwOeThYpCv2ZQS4Whz1SvqFBUIFHnrtsYwwOusikqq2/SwYfd8xf6SqgRFffTquVBRQAaSzOlnloB/MGG+9EYzLXtnc+c2kC5seQ7qaFUPsfWkXmXTpsrRys323eHoT1bb75AyNqmg84kUCD/lme6wJNTdR37In0iHdygkVqbGpbXovmIVjhL4q30VZ1ZweXI="
    );

    public static final Skin HUAHWI = new Skin(
            "eyJ0aW1lc3RhbXAiOjE1ODY0ODUxNTAyODAsInByb2ZpbGVJZCI6IjcwYTQzM2NlN2FmOTQwMzg5MTIyYmYyMzNlZjc2MWE1IiwicHJvZmlsZU5hbWUiOiJIdWFod2kiLCJzaWduYXR1cmVSZXF1aXJlZCI6dHJ1ZSwidGV4dHVyZXMiOnsiU0tJTiI6eyJ1cmwiOiJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlL2E0NzgwYTJhMTdlMzYzYzE0YjA3OGI2YmE3ZTYxYmQ1YjA5M2ZkYTRmZjE0MGRiNzA0YzRlMjVmNWM5OTAzZjYifSwiQ0FQRSI6eyJ1cmwiOiJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlL2U3ZGZlYTE2ZGM4M2M5N2RmMDFhMTJmYWJiZDEyMTYzNTljMGNkMGVhNDJmOTk5OWI2ZTk3YzU4NDk2M2U5ODAifX19",
            "jbCzew2qJXGl7Knn3uqGFntDTuMSDG53ToQNUe6H6DbfqzTi/MvPrPjY70DC6NHMszn/Tx+njie+Zez7BQIUBVra+B4ep8HG3KY0JjndvzW2kFiZiZJpoEDVBb2aJ+lfd9KlruhPpz/z8q7t9or9xd4NGuYfKzov4jsYcxVFMjZ71YQcx67D7lbvzdg75qqSxVAlEgei88yhfkqtIEP8KcN7+70gffb6PYldbXJvHDeWaILCNve2e2Qm9OBaWtynBB9aUJ+nVoD96P3KVroBB8Ia10A2238HGWrFZEgFbZ92C/9j2Z8DRkPzeFOzW/DyelGSU7nT02bDqV9/37EnFbsOHkJUVeeMgoV8k/0ulgVkfBd5Iw2VsravCj1tf/B+DCveKxDV9IOX+DZlKpVb3p4N7ZwIu70yA/ejDCCIKj5zqQ6JEh6D3RiLAwIKMEDmnnH4hv7SFdaPvFcrghawC4ZoQiR4QWrqsp/i35dpeisdZkmuh89SUZm3+8eIaG9mKOINU9ml1V5TXiJ9MC9ty45utXCk00KbdaPyWNLHid2h/PplE9FeR71CwSLpSHEDjwVPcKvOQixYDHJG+IPwpZCwnyzbpxkubyZAGWUBsxuoB2BYXc6atUG3EAtaNNcO+ZdAiDgIiBrnTa97Sp/gBTxpW9wh+itW7o0XPh54YKk="
    );

    public static final Skin PRIVATE = new Skin(
            "ewogICJ0aW1lc3RhbXAiIDogMTU5MTkwMjA2OTUyNCwKICAicHJvZmlsZUlkIiA6ICJhNzFjNTQ5MmQwNTE0ZDg3OGFiOTEwZmRmZmRmYzgyZiIsCiAgInByb2ZpbGVOYW1lIiA6ICJBcHBsZTU0NDciLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZjA3NWMyM2VlMzA2NzM0YzQ1MGU5MjQyYmJmYjgzMDljZGNlOTI4NjNhODAzNzYzYzNmOGM1NmZiOTljMDVkYyIsCiAgICAgICJtZXRhZGF0YSIgOiB7CiAgICAgICAgIm1vZGVsIiA6ICJzbGltIgogICAgICB9CiAgICB9CiAgfQp9",
            "xnwJakS46QfJ6upXZieMdrE+QbxgfsuJQEgsrvf3IMSmkRiKxqz8xVj6HNrZpqsvY8YtuipDTl8uTLfd0/s+CKrsx1yStYGolg72+ZYL/kj5j4zSe/+TwXOHNlVJr88ZOXmP03UmSjwewHDUGSz3awb8QFWSdrq8WKE+jjr1THZ5zfmIqpFLRlNYLDRsq3+igrrvbDdjFKIR4eA6p+SLbCf15JqH+yRfPAMfCXu1QEV7wFT0FRhp5iq1A3eeBb2L/9KJf9/V/sZmr/oD1EbCSFV9lkB2iVVT/5NiIWTooTgi3UcoKoON3h6rCBUL7Xml4WDiOjpaEMx6HLVLrBTKTCM9YromyvdofOPKxXvaQ/A++EbRYVO8GWCbY1jmxfyEhkeimo1/PG0X8qDGxEvsIp9e22iMka6nU5MddVXrDxRdwG1X2SeH6q0xA91QcO4YNmCgtc90VwGOFB7ksJ43E8WaDJoTeHzOjdQluEFTjvGvVCgwLi84uN9n1qKauukml1Ek8xqaivOAYn/lmA5QTT+magN1iKAjtQ4Gz7EI1hDITfVHOc3z9/hWvAsgNAU7GbK9negtS2JIdfTKJPTjcL4DLoyZor/zJdTLPNKvpHg6ywXp33emeJLxqcGbsr2ER+RUEluW63vsfMs39Sly1nNh3ZZZHRYUA7GH0K5tsw8="
    );

    public static final Skin WARRIOR = new Skin(
            "ewogICJ0aW1lc3RhbXAiIDogMTYyMjg1NTA2ODE0NywKICAicHJvZmlsZUlkIiA6ICIzNDkxZjJiOTdjMDE0MWE2OTM2YjFjMjJhMmEwMGZiNyIsCiAgInByb2ZpbGVOYW1lIiA6ICJKZXNzc3N1aGgiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMWJmODJjOGE4MDUyYjdhNWNmOWE0NjIwMTdiYzc1YWM5YmQ1MzhlZTAyMTI2NWJmMTZkOWMwN2UyYmY5OTcxOCIKICAgIH0KICB9Cn0=",
            "tQFlda5h85o4whZwuTV+26K+7MkMy2rPGQc86JbUC7YxWyfY/X3I3jHRjl4umH1QZkCOpjZYNIKbBv49ov/dJltk1/brHLcBEvcdned92yh9miq4WXENrD0JTVVrOoykTJeaVHEL42Gke0LRbMUMlFaCoUL2o3MBRJoCYVA8i10FYlgLd1WzgQE56xvuAfd08r3ah5pahfKJ+3NEr6dMdy80AujvZqQBTJqcv8VchIJAchwZCehjmXYLKgzAi79AcQCQnPxHNP8vXs4xKFQRsg5zI71rBO6lkCmhGOoda9pZCe8Xr+vMVehpn5wvLwah3fV1pUOZEWDXa+ayX7YnjZQiNG5vXI6ue4Cb0gfgSOHSXhmF3ttgZvuxfoeu7oteM4LWEQc1vKEJR3RY/yYmjjsvIxbL+8ZgC0X8Tiq32+7XAEtyDs1OJiqcRXwMN6exb5+XCte2l3Qt83iyAqJnj8OUb+ZD90bOgTylfDZQI5S4NgZqPK3eg6MNQc0p/K4Jt1R87OnDK0ITOhYqnki0L0M0HJVBqQZBVOPa0ERr6s9hCG9VyW6GZU2/r5YeQUXu2QjKnq1/fUXWhskocH3msMVgLlot7QfLa/i+/5HWnY4pF/xLxLp7JRy+NvNphAHmSaQyfmUuj0sQCuGkDjprR7QEfyvmtMl3jwXwpjIpL/8="
    );

    public static final Skin KRONA = new Skin(
            "ewogICJ0aW1lc3RhbXAiIDogMTczMjQwODQ0MDIwMCwKICAicHJvZmlsZUlkIiA6ICJlOGI2MWYyM2M3YTE0MzcyYjBhMTMyNDQyYzU5ZWUxMCIsCiAgInByb2ZpbGVOYW1lIiA6ICJLcm9uYU1DU0ciLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvODU1NjU4ZGJlOWRkZmYzZTZmZjI3OTQxM2U5MGRjOWM0MGMwYTgyNzIxMDNkMWFjYTJhNzg2YjljMmVlYjFjYyIsCiAgICAgICJtZXRhZGF0YSIgOiB7CiAgICAgICAgIm1vZGVsIiA6ICJzbGltIgogICAgICB9CiAgICB9LAogICAgIkNBUEUiIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlL2NkOWQ4MmFiMTdmZDkyMDIyZGJkNGE4NmNkZTRjMzgyYTc1NDBlMTE3ZmFlN2I5YTI4NTM2NTg1MDVhODA2MjUiCiAgICB9CiAgfQp9",
            "AVH4AKTsrJlHwl6inMQSWDs+zG5vnperF2uWOuMuTGKmqDrKooQzjjb3l2z4aHbblQjuDW1T3tEPKQW6jwdveTB7ur8Ujjg0ru1QRax+2p51JxOnyCyC6J+kGp2RUIidHkjFJw0nhkz73XzoIPbcCqCeiiDs2+VbmvTVl39V7ynEWXUQNEMiiyh9M0TVSIjMOi6vYCsO6oUjBo1vjrmzeYWU6PRgxL267lpzJ6HaOOaRIMqnER3ycUb5eqBdnYxRdWCxv3KUMaHls9Cwd19Yp2R9aunddpzLGzT1EfBOAUhcpzO6O9DnrkdEu/Ud41OavqNofcWX5a9kcs+oSEMrf06ToA6GiqF8a5TMjEhmowdUj1pkFkWge4zLHnJtc2uaZ6+ZbD2PF4P6pYWj702GFFAzf7uDIEX5l1KK8lfvzj9mnJ04fbluMxhMnnafnH+/TXyfG1NbZ7NbpT4v1PfosKtpzulszFiukwI3pT2lj0T7pAPG3LmL3R7d2NLjwavwoG62Y/87M2YxUQk88YI3faPfpEDLO6Bq3C69Pw3vhji17dRvHy9TPA/paqZQy8sCd2sa7IEJxPOFZqmXqUK3dAFwq3uroQKOJw2q2KTakGnkaKU3WASpaUhs9odBTmJQV2kmlzUnvEKiJCg1lGfBCcgky9xU1eTKF7/5fO+HZMU="
    );

    private final String value;
    private final String signature;
    @Getter(AccessLevel.NONE)
    private final int cachedHashCode;
    @Getter(AccessLevel.NONE)
    private final List<TextureProperty> texture;

    public Skin(@NonNull String value, String signature) {
        this.value = value;
        this.signature = signature;
        this.cachedHashCode = 31 * value.hashCode() + Objects.hashCode(signature);
        this.texture = Collections.singletonList(new TextureProperty("textures", value, signature));
    }

    /**
     * Looks up a player's skin from Mojang on a background thread. Successful lookups are cached in a bounded cache
     * and concurrent requests for the same UUID share one HTTP request. The future fails if Mojang can't be reached,
     * rate-limits the request, or the player has no skin.
     */
    public static CompletableFuture<Skin> fetch(@NonNull UUID uuid) {
        CompletableFuture<Skin> existing = CACHE.get(uuid);
        if (existing != null) {
            return existing;
        }

        CompletableFuture<Skin> created = new CompletableFuture<>();
        CompletableFuture<Skin> previous = CACHE.putIfAbsent(uuid, created);
        if (previous != null) {
            return previous;
        }

        try {
            LOOKUP_EXECUTOR.execute(() -> {
                try {
                    Skin skin = download(uuid);
                    created.complete(skin);
                    trackCacheEntry(uuid);
                } catch (Throwable error) {
                    CACHE.remove(uuid, created);
                    created.completeExceptionally(error);
                }
            });
        } catch (Throwable error) {
            CACHE.remove(uuid, created);
            created.completeExceptionally(error);
        }
        return created;
    }

    /** @return whether both skins show the same texture */
    public boolean matches(Skin skin) {
        return equals(skin);
    }

    /** @return the texture as a game profile property list */
    public List<TextureProperty> toTexture() {
        return texture;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Skin)) {
            return false;
        }
        Skin other = (Skin) o;
        if (this.cachedHashCode != other.cachedHashCode) {
            return false;
        }
        return value.equals(other.value) && Objects.equals(signature, other.signature);
    }

    @Override
    public int hashCode() {
        return cachedHashCode;
    }

    private static void trackCacheEntry(UUID uuid) {
        CACHE_ORDER.add(uuid);
        while (CACHE.size() > MAX_CACHE_SIZE) {
            UUID oldest = CACHE_ORDER.poll();
            if (oldest == null) {
                break;
            }
            CACHE.remove(oldest);
        }
    }

    private static Executor createLookupExecutor() {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                4,
                4,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(),
                task -> {
                    Thread thread = new Thread(task, "legacy-tab-skin-lookup");
                    thread.setDaemon(true);
                    return thread;
                }
        );
        executor.allowCoreThreadTimeOut(true);
        return executor;
    }

    private static Skin download(UUID uuid) {
        // Throws on HTTP errors such as rate limiting, and returns null on network errors
        List<TextureProperty> properties = MojangAPIUtil.requestPlayerTextureProperties(uuid);
        if (properties == null) {
            throw new IllegalStateException("Could not reach Mojang to look up the skin of " + uuid);
        }

        for (int i = 0, size = properties.size(); i < size; i++) {
            TextureProperty property = properties.get(i);
            if ("textures".equals(property.getName())) {
                return new Skin(property.getValue(), property.getSignature());
            }
        }
        throw new IllegalStateException(uuid + " has no skin");
    }
}
