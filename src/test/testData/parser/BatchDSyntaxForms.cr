private enum PageFlags : UInt32
  Present   = 0,
  ReadWrite = 1,
end

alias ValTup = NamedTuple(Name: String, Value: Int32)

def shards_and_hetzner(graph, name, flag)
  return [] of Int32 unless vertex = @vertex = graph.delete(name)
  {% for ivar in @type.instance_vars %}
    %value = @{{ ivar.name }}
    if %value.responds_to?(:x)
      %value.x
    elsif %value.is_a?(Array)
      %value.size
    end
  {% end %}
  flag ? <<-YAML
    key: val
    YAML
    : ""
end

def asm_and_casts(lo, hi, msr, port, val, ptr, data, func)
  asm("rdmsr" : "={eax}"(lo), "={edx}"(hi) : "{ecx}"(msr) :: "volatile")
  asm("outb $1, $0" :: "{dx}"(port), "{al}"(val) :: "volatile")
  asm("" : {{ "={rax}" }}(ptr))
  a = self.as UInt8*
  b = pointerof(func).as {Void*, Void*}*
  raise "bad" unless data.is_a? UInt8*
  Serial.print as(Void*), a, b
end

class PlaceOSForms
  define_xml_type(SystemInfo, {
    "ProductEdition" => edition : String,
    "ProtocolVersion" => protocol : Int32,
  })

  getter({{key.id}} : String?) { guest.not_nil!.{{key.id}} }

  def logging(format : String = "common", *, for : String = "halite")
    opts = {for: for}
    for(format, opts)
  end

  def update(auth : ::PlaceOS::Model::{{auth_type.id}}Authentication) : ::PlaceOS::Model::{{auth_type.id}}Authentication
    Log.context.set({{auth_type.id.underscore}}_id: auth)
    module_id.try &->self.locate_module(String)
    fn = (->Kernel.kcpuex{{ i.id }}).pointer.address
    x = auth ? auth : (self[:a] = self[:b] = nil)
    if inst = Booking.find?(<<-SQL, auth)
        SELECT 1
      SQL
      inst
    end
    {% begin %}
      {% for type in @type.subclasses %}
        {{type}}.parse?(auth) || \
      {% end %}
      nil
    {% end %}
    {fn, x}
  end
end
