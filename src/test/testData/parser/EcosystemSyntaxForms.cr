alias RateLimit = NamedTuple(to: Int32, within: Time::Span)

class ::Channel
end

macro check_pipe
  {% raise <<-ERROR
    You can't do that!
    ERROR
  %}
end

def real_path(path, fallback)
  if path.starts_with?("/")
    path
  end || fallback
end

def configure(config, dir, ch)
  follower = config.dup.tap &.data_dir = dir
  header({class: "header"})
  active = select
  when v = ch.receive
    v
  else
    nil
  end
  msg = "#{nodes.map(&->id(Node)).join(", ")}:#{%w(x y).sample}"
  {follower, active, msg}
end
