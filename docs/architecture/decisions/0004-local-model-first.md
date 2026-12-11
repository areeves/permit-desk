# 0004: Local model first

**Status:** Accepted

**Context:** Anyone cloning the repo should be able to try the AI features without an account or a key. The tasks are narrow extraction.

**Decision:** Ollama in Docker Compose is the first real adapter, with a fake for tests. Public models are optional and later.

**Consequences:** Easy to try and nothing leaves the machine. The first start downloads several gigabytes, responses are slow on a CPU, and a small model may be less accurate.
