macro method_missing(call)
  original = if x = @args[:class]?
    "#{x} "
  else
    ""
  end
  {{ call.name }}
end

def lint_and_track(errors, cache, node)
  begin
    run_lint
  rescue e : Exception
    errors << e
  end if errors.empty?
  return {cache[node] = Nodes{node}, Int32::MAX}
end

def heredocs_and_percent(config)
  config.custom_configs["k"] = <<-YAML
    api_key: "secret"
    YAML
  with_launcher(<<-INI) do |launcher|
    [main]
    INI
    launcher
  end
  execute(
    (
      <<-SQL
        SELECT 1
        SQL
    ),
    body: <<-FORMDATA
      hello
      FORMDATA
      .gsub('\n', "\r\n")
  )
  msg = %('a') \
        %( b)
  msg
end

macro requires_together(*fields)
  @@groups << {{fields.map { |field| field.id.stringify }}}.to_a
end

def lavinmq_macros(stats_details, file_path)
  {% for sm in METRICS %}
    getter {{ sm.id }} : Int64
    {{ sm.id }}_rate += stats_details[:{{ sm.id }}_details][:rate]
  {% end %}
  case file_path
  {{ run("./static/bake") }}
  end
end

def {{ field_id }}=({{ field_id }} : ::JSON::Serializable)
end

__marten_defined?(::MySql::ResultSet) do
  class MySql::ResultSet < DB::ResultSet
  end
end
